package com.example.connectors

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceTelemetry(
    val batteryPct: Int,
    val isCharging: Boolean,
    val tempC: Double,
    val storageFreeGb: Double,
    val storageUsedGb: Double,
    val storageTotalGb: Double,
    val ramFreeGb: Double,
    val ramUsedGb: Double,
    val ramTotalGb: Double,
    val networkLabel: String,
) {
    val storageUsedPct: Int
        get() = if (storageTotalGb > 0.0) ((storageUsedGb / storageTotalGb) * 100.0).toInt().coerceIn(0, 100) else 0
    val ramUsedPct: Int
        get() = if (ramTotalGb > 0.0) ((ramUsedGb / ramTotalGb) * 100.0).toInt().coerceIn(0, 100) else 0
}

class DeviceStatsConnector(private val context: Context) : Connector {
    override val id = "device"
    override val name = "Device Stats"
    override val supportedBindings = setOf(
        "device.time",
        "device.battery",
        "device.storage",
        "device.ram",
        "device.network",
    )

    companion object {
        internal const val CHARGING_HINT_TTL_MS = 4_000L

        @Volatile
        private var chargingHint: Boolean? = null

        @Volatile
        private var chargingHintAtMs: Long = 0L

        fun setChargingHint(isCharging: Boolean, nowMs: Long = System.currentTimeMillis()) {
            chargingHint = isCharging
            chargingHintAtMs = nowMs
        }

        fun clearChargingHint() {
            chargingHint = null
            chargingHintAtMs = 0L
        }

        internal fun activeChargingHint(nowMs: Long = System.currentTimeMillis()): Boolean? {
            val hint = chargingHint ?: return null
            return if (nowMs - chargingHintAtMs in 0L..CHARGING_HINT_TTL_MS) hint else null
        }

        internal fun resolveChargingState(
            plugged: Int,
            status: Int,
            bmIsCharging: Boolean,
            nowMs: Long = System.currentTimeMillis(),
        ): Boolean {
            activeChargingHint(nowMs)?.let { return it }
            return plugged != 0 && (
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL ||
                    bmIsCharging
                )
        }
    }

    fun readTelemetry(batteryIntentOverride: Intent? = null): DeviceTelemetry {
        val batteryIntent = batteryIntentOverride
            ?: context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val isCharging = resolveChargingState(
            plugged = plugged,
            status = status,
            bmIsCharging = bm?.isCharging == true,
        )
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10.0

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.totalBytes.coerceAtLeast(1L)
        val freeBytes = statFs.availableBytes.coerceAtLeast(0L)
        val gb = 1024.0 * 1024.0 * 1024.0
        val storageTotalGb = totalBytes / gb
        val storageFreeGb = freeBytes / gb
        val storageUsedGb = (totalBytes - freeBytes).coerceAtLeast(0L) / gb

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val ramTotalGb = (memInfo.totalMem.coerceAtLeast(1L)) / gb
        val ramFreeGb = memInfo.availMem.coerceAtLeast(0L) / gb
        val ramUsedGb = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L) / gb

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val netLabel = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        return DeviceTelemetry(
            batteryPct = pct,
            isCharging = isCharging,
            tempC = tempC,
            storageFreeGb = storageFreeGb,
            storageUsedGb = storageUsedGb,
            storageTotalGb = storageTotalGb,
            ramFreeGb = ramFreeGb,
            ramUsedGb = ramUsedGb,
            ramTotalGb = ramTotalGb,
            networkLabel = netLabel,
        )
    }

    override suspend fun checkAvailability(): ConnectorStatus = ConnectorStatus(
        id = id,
        name = name,
        description = "Live battery, charging state, temperature, storage, RAM, and network status.",
        availability = DataAvailability.READY,
        permissionSummary = "No special permissions required",
        whatLeavesDevice = "Nothing leaves your phone",
        lastUpdatedMs = System.currentTimeMillis(),
        statusDetail = "Always available offline",
        playPolicyNote = "Uses standard read-only Android APIs.",
    )

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(now))
        val t = readTelemetry()

        return listOf(
            BindingValue(
                bind = "device.time",
                displayValue = timeFmt,
                secondaryText = dateFmt,
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "device.battery",
                displayValue = "${t.batteryPct}%",
                numericValue = t.batteryPct.toDouble(),
                goalValue = 100.0,
                secondaryText = if (t.isCharging) "Charging · ${String.format(Locale.US, "%.0f", t.tempC)}°C" else "On battery · ${String.format(Locale.US, "%.0f", t.tempC)}°C",
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "device.storage",
                displayValue = "${String.format(Locale.US, "%.1f", t.storageFreeGb)} GB",
                numericValue = t.storageUsedPct.toDouble(),
                goalValue = 100.0,
                secondaryText = "${String.format(Locale.US, "%.0f", t.storageUsedGb)}/${String.format(Locale.US, "%.0f", t.storageTotalGb)} GB used",
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "device.ram",
                displayValue = "${String.format(Locale.US, "%.1f", t.ramUsedGb)} GB",
                numericValue = t.ramUsedPct.toDouble(),
                goalValue = 100.0,
                secondaryText = "of ${String.format(Locale.US, "%.1f", t.ramTotalGb)} GB RAM",
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "device.network",
                displayValue = t.networkLabel,
                secondaryText = if (t.networkLabel == "Offline") "Local cache active" else "Ready to sync",
                updatedAtMs = now,
            ),
        )
    }
}
