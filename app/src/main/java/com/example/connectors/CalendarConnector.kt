package com.example.connectors

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val allDay: Boolean,
    val location: String = "",
    val displayColor: Int? = null,
) {
    fun timeLabel(zone: ZoneId = ZoneId.systemDefault()): String {
        if (allDay) return "All day"
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        return fmt.format(Date(startMs))
    }

    fun compactStartDay(zone: ZoneId = ZoneId.systemDefault()): LocalDate {
        return Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()
    }
}

class CalendarConnector(private val context: Context) : Connector {
    override val id = "calendar"
    override val name = "On-Device Calendar"
    override val supportedBindings = setOf("calendar.today", "calendar.next_event")

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun readEventsInRange(
        startMs: Long,
        endMs: Long,
        maxCount: Int = 40,
    ): List<CalendarEventItem> {
        if (!hasPermission()) return emptyList()
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, startMs)
        ContentUris.appendId(builder, endMs)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DISPLAY_COLOR,
        )

        val results = mutableListOf<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                while (cursor.moveToNext() && results.size < maxCount) {
                    val eventId = if (idIdx >= 0) cursor.getLong(idIdx) else results.size.toLong()
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().trim().ifBlank { "Untitled event" } else "Event"
                    val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else startMs
                    val end = if (endIdx >= 0) cursor.getLong(endIdx) else begin
                    val allDay = if (allDayIdx >= 0) cursor.getInt(allDayIdx) == 1 else false
                    val location = if (locIdx >= 0) cursor.getString(locIdx).orEmpty().trim() else ""
                    val color = if (colorIdx >= 0 && !cursor.isNull(colorIdx)) cursor.getInt(colorIdx) else null
                    results.add(
                        CalendarEventItem(
                            id = eventId,
                            title = title,
                            startMs = begin,
                            endMs = end,
                            allDay = allDay,
                            location = location,
                            displayColor = color,
                        )
                    )
                }
            }
        }
        return results
    }

    fun readEventsForDay(date: LocalDate): List<CalendarEventItem> {
        val zone = ZoneId.systemDefault()
        val startMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
        return readEventsInRange(startMs, endMs, maxCount = 24)
    }

    fun readMonthEventDays(year: Int, month: Int): Set<Int> {
        if (!hasPermission()) return emptySet()
        val zone = ZoneId.systemDefault()
        val first = LocalDate.of(year, month, 1)
        val last = first.plusMonths(1).minusDays(1)
        val startMs = first.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
        val events = readEventsInRange(startMs, endMs, maxCount = 120)
        val days = mutableSetOf<Int>()
        events.forEach { ev ->
            val evStart = ev.compactStartDay(zone)
            val evEnd = Instant.ofEpochMilli(ev.endMs.coerceAtLeast(ev.startMs)).atZone(zone).toLocalDate()
            var d = maxOf(evStart, first)
            val endDay = minOf(evEnd, last)
            var guard = 0
            while (!d.isAfter(endDay) && guard < 32) {
                days.add(d.dayOfMonth)
                d = d.plusDays(1)
                guard++
            }
        }
        return days
    }

    override suspend fun checkAvailability(): ConnectorStatus {
        val granted = hasPermission()
        return ConnectorStatus(
            id = id,
            name = name,
            description = "Reads upcoming events, month grid dots, and agendas from Android CalendarContract.",
            availability = if (granted) DataAvailability.READY else DataAvailability.NEEDS_PERMISSION,
            permissionSummary = "READ_CALENDAR (runtime, optional)",
            whatLeavesDevice = "Nothing by default; only sent to AI if you opt in",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = if (granted) "Connected to device calendar" else "Grant Calendar access to display events",
            playPolicyNote = "Narrow read-only permission; no cloud OAuth scopes required.",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        if (!hasPermission()) {
            return listOf(
                BindingValue(
                    bind = "calendar.today",
                    displayValue = "Permission needed",
                    secondaryText = "Grant Calendar access",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
                BindingValue(
                    bind = "calendar.next_event",
                    displayValue = "Locked",
                    secondaryText = "Enable READ_CALENDAR",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
            )
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val endRange = today.plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        val allUpcoming = runCatching {
            readEventsInRange(now - 60_000L, endRange, maxCount = 24)
                .filter { it.endMs >= now || it.allDay }
        }.getOrElse { err ->
            return listOf(
                BindingValue(
                    bind = "calendar.today",
                    displayValue = "Error",
                    secondaryText = err.localizedMessage ?: "Calendar read failed",
                    availability = DataAvailability.ERROR,
                    updatedAtMs = now,
                ),
                BindingValue(
                    bind = "calendar.next_event",
                    displayValue = "Error",
                    secondaryText = "Tap to retry",
                    availability = DataAvailability.ERROR,
                    updatedAtMs = now,
                ),
            )
        }

        val todayEvents = allUpcoming.filter { it.compactStartDay(zone) == today }
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())

        // Always keep full event title in listItems ("<title>|<timeLabel>|<allDay>")
        val encodedList = (if (todayEvents.isNotEmpty()) todayEvents else allUpcoming)
            .take(6)
            .map { ev ->
                val whenStr = when {
                    ev.allDay && ev.compactStartDay(zone) == today -> "All day"
                    ev.allDay -> "${dayFmt.format(Date(ev.startMs))} · All day"
                    ev.compactStartDay(zone) == today -> timeFmt.format(Date(ev.startMs))
                    else -> "${dayFmt.format(Date(ev.startMs))} ${timeFmt.format(Date(ev.startMs))}"
                }
                "$whenStr · ${ev.title}"
            }

        val first = todayEvents.firstOrNull { !it.allDay && it.startMs >= now - 15 * 60_000L }
            ?: allUpcoming.firstOrNull { !it.allDay && it.startMs >= now - 15 * 60_000L }
            ?: todayEvents.firstOrNull()
            ?: allUpcoming.firstOrNull()

        // IMPORTANT FIX: displayValue is ALWAYS the real event title (never truncated "All day ")
        val nextTitle = first?.title ?: "No upcoming events"
        val nextSub = if (first == null) {
            "Clear for the next 7 days"
        } else if (first.allDay) {
            val isToday = first.compactStartDay(zone) == today
            if (isToday) "All day · Today" else "All day · ${dayFmt.format(Date(first.startMs))}"
        } else {
            val minsUntil = ((first.startMs - now) / 60_000L)
            val countdown = when {
                minsUntil <= 0 -> "Happening now"
                minsUntil < 60 -> "In ${minsUntil}m"
                minsUntil < 1440 -> "In ${minsUntil / 60}h ${minsUntil % 60}m"
                else -> "In ${minsUntil / 1440}d"
            }
            "${timeFmt.format(Date(first.startMs))} · $countdown"
        }

        return listOf(
            BindingValue(
                bind = "calendar.today",
                displayValue = if (todayEvents.isEmpty()) "0 events" else "${todayEvents.size} today",
                numericValue = todayEvents.size.toDouble(),
                secondaryText = if (todayEvents.isEmpty()) "${allUpcoming.size} in next 7 days" else "Today's schedule",
                listItems = encodedList,
                availability = DataAvailability.READY,
                updatedAtMs = now,
                isMaskedSensitive = true,
            ),
            BindingValue(
                bind = "calendar.next_event",
                displayValue = nextTitle,
                numericValue = first?.startMs?.toDouble(),
                secondaryText = nextSub,
                availability = DataAvailability.READY,
                updatedAtMs = now,
                isMaskedSensitive = true,
            ),
        )
    }
}
