package com.example.connectors

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.data.local.AppRepository

/**
 * Digital-Wellbeing-style Screen-On Time & per-app foreground usage engine.
 * Parses chronological UsageEvents strictly clipped to [local midnight, now]:
 * - Closes open sessions on SCREEN_NON_INTERACTIVE, KEYGUARD_SHOWN, and DEVICE_SHUTDOWN
 * - Retroactively credits apps already open at midnight
 * - Excludes default home launcher, System UI, keyboards, and core Android packages
 */
class UsageStatsConnector(private val context: Context) : Connector {
    override val id = "usage"
    override val name = "Screen Time (Usage Access)"
    override val supportedBindings = setOf("usage.screen_time", "usage.top_apps")

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    companion object {
        internal val DEFAULT_EXCLUDED_PACKAGES: Set<String> = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.google.android.healthconnect.controller",
            "com.android.healthconnect.controller",
            "com.google.android.captiveportallogin",
            "com.android.captiveportallogin",
            "com.google.android.inputmethod.latin",
            "com.android.inputmethod.latin",
            "com.google.android.apps.wellbeing",
            "com.android.settings.intelligence",
            "com.google.android.gms",
            "com.google.android.setupwizard",
            "com.google.android.apps.healthdata",
            "com.google.android.apps.nexuslauncher",
            "com.android.launcher3",
            "com.sec.android.app.launcher",
        )
    }

    internal fun excludedPackages(): Set<String> {
        val excluded = DEFAULT_EXCLUDED_PACKAGES.toMutableSet()
        // Dynamically exclude every home launcher on the device (just like Digital Wellbeing)
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        runCatching {
            val pm = context.packageManager
            val flagsDefault = PackageManager.MATCH_DEFAULT_ONLY
            val flagsAll = PackageManager.MATCH_ALL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(flagsDefault.toLong()))
                    .forEach { ri -> ri.activityInfo?.packageName?.let { excluded.add(it) } }
                pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(flagsAll.toLong()))
                    .forEach { ri -> ri.activityInfo?.packageName?.let { excluded.add(it) } }
                pm.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(flagsDefault.toLong()))
                    ?.activityInfo?.packageName?.let { excluded.add(it) }
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(homeIntent, flagsDefault)
                    .forEach { ri -> ri.activityInfo?.packageName?.let { excluded.add(it) } }
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(homeIntent, flagsAll)
                    .forEach { ri -> ri.activityInfo?.packageName?.let { excluded.add(it) } }
                @Suppress("DEPRECATION")
                pm.resolveActivity(homeIntent, flagsDefault)
                    ?.activityInfo?.packageName?.let { excluded.add(it) }
            }
        }
        return excluded
    }

    private fun resolveAppLabel(pm: PackageManager, pkg: String): String {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(pkg, 0)
            }
            pm.getApplicationLabel(info).toString()
        }.getOrElse {
            pkg.substringAfterLast('.').replaceFirstChar { ch -> ch.uppercaseChar() }
        }
    }

    private fun computeExactTodayUsage(): Map<String, Long> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val startOfDay = AppRepository.startOfTodayMs()
        val now = System.currentTimeMillis()
        if (now <= startOfDay) return emptyMap()

        val excluded = excludedPackages()
        val events = runCatching { usm.queryEvents(startOfDay, now) }.getOrNull() ?: return emptyMap()
        val event = UsageEvents.Event()

        // Track active foreground activity timestamp per package
        val activeSince = mutableMapOf<String, Long>()
        val seenAnyEvent = mutableSetOf<String>()
        val totals = mutableMapOf<String, Long>()

        fun closeAllActive(atMs: Long) {
            for ((pkg, startMs) in activeSince) {
                val dur = (atMs - startMs).coerceAtLeast(0L)
                if (dur > 0L) totals[pkg] = (totals[pkg] ?: 0L) + dur
            }
            activeSince.clear()
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val ts = event.timeStamp.coerceIn(startOfDay, now)
            val type = event.eventType

            when (type) {
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_SHOWN,
                UsageEvents.Event.DEVICE_SHUTDOWN,
                -> {
                    closeAllActive(ts)
                    continue
                }
            }

            val pkg = event.packageName ?: continue
            if (pkg in excluded) {
                // Switching to launcher pauses any previous active app
                if (type == UsageEvents.Event.ACTIVITY_RESUMED) {
                    closeAllActive(ts)
                }
                continue
            }

            when (type) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    seenAnyEvent.add(pkg)
                    if (!activeSince.containsKey(pkg)) {
                        // Single foreground app at a time prevents double-counting split/transition overlaps
                        closeAllActive(ts)
                        activeSince[pkg] = ts
                    }
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED,
                -> {
                    val startMs = activeSince.remove(pkg)
                    if (startMs != null) {
                        val dur = (ts - startMs).coerceAtLeast(0L)
                        if (dur > 0L) totals[pkg] = (totals[pkg] ?: 0L) + dur
                    } else if (pkg !in seenAnyEvent && type == UsageEvents.Event.ACTIVITY_PAUSED) {
                        // Midnight carry-over: app was already open before 00:00 and paused after 00:00
                        val dur = (ts - startOfDay).coerceAtLeast(0L)
                        if (dur in 1L..2 * 60 * 60 * 1000L) {
                            totals[pkg] = (totals[pkg] ?: 0L) + dur
                        }
                        seenAnyEvent.add(pkg)
                    }
                }
            }
        }

        // Only credit still-open foreground app up to now if screen is currently awake/interactive
        if (pm?.isInteractive != false) {
            closeAllActive(now)
        }
        return totals
    }

    override suspend fun checkAvailability(): ConnectorStatus {
        val granted = hasUsageAccess()
        return ConnectorStatus(
            id = id,
            name = name,
            description = "Exact midnight-to-now screen time excluding launcher & System UI (like Digital Wellbeing).",
            availability = if (granted) DataAvailability.READY else DataAvailability.NEEDS_PERMISSION,
            permissionSummary = "Usage Access (turned on in System Settings)",
            whatLeavesDevice = "Nothing leaves your phone",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = if (granted) "Connected — using live UsageEvents stream" else "Turn on Usage Access in Settings",
            playPolicyNote = "Opt-in only; never uses Accessibility Service.",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        if (!hasUsageAccess()) {
            return listOf(
                BindingValue(
                    bind = "usage.screen_time",
                    displayValue = "Locked",
                    secondaryText = "Enable Usage Access",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
                BindingValue(
                    bind = "usage.top_apps",
                    displayValue = "Locked",
                    secondaryText = "Enable Usage Access in Settings",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
            )
        }

        val aggregated = computeExactTodayUsage()
        val totalMs = aggregated.values.sum()
        val totalMin = (totalMs / 60_000L).toInt()
        val formattedTotal = if (totalMin >= 60) "${totalMin / 60}h ${totalMin % 60}m" else "${totalMin}m"

        val pm = context.packageManager
        val topApps = aggregated.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { (pkg, ms) ->
                val label = resolveAppLabel(pm, pkg)
                val mins = (ms / 60_000L).toInt()
                "$label · ${if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"}"
            }

        return listOf(
            BindingValue(
                bind = "usage.screen_time",
                displayValue = formattedTotal,
                numericValue = totalMin.toDouble(),
                goalValue = 240.0,
                secondaryText = "Today (excl. launcher)",
                availability = DataAvailability.READY,
                updatedAtMs = now,
                isMaskedSensitive = true,
            ),
            BindingValue(
                bind = "usage.top_apps",
                displayValue = topApps.firstOrNull() ?: "No usage recorded yet",
                secondaryText = "Today's foreground apps",
                listItems = topApps,
                availability = DataAvailability.READY,
                updatedAtMs = now,
                isMaskedSensitive = true,
            ),
        )
    }

    data class AppUsageEntry(
        val packageName: String,
        val label: String,
        val durationMs: Long,
        val sharePct: Float,
    ) {
        val minutes: Int get() = (durationMs / 60_000L).toInt()
        val formatted: String
            get() = if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"
    }

    fun readDetailedUsage(maxApps: Int = 12): Pair<Long, List<AppUsageEntry>> {
        if (!hasUsageAccess()) return 0L to emptyList()
        val aggregated = computeExactTodayUsage()
        val totalMs = aggregated.values.sum().coerceAtLeast(0L)
        val pm = context.packageManager
        val list = aggregated.entries
            .sortedByDescending { it.value }
            .take(maxApps)
            .map { (pkg, ms) ->
                val label = resolveAppLabel(pm, pkg)
                AppUsageEntry(
                    packageName = pkg,
                    label = label,
                    durationMs = ms,
                    sharePct = if (totalMs > 0L) (ms.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f,
                )
            }
        return totalMs to list
    }
}
