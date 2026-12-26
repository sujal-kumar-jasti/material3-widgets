package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "m3w_preferences")

data class ReminderItem(
    val id: String,
    val text: String,
    val done: Boolean = false,
) {
    companion object {
        val defaultList = listOf(
            ReminderItem("r1", "Morning stretch & water"),
            ReminderItem("r2", "Review today's calendar"),
            ReminderItem("r3", "25 min deep focus block"),
        )

        fun decode(raw: String?): List<ReminderItem> {
            if (raw.isNullOrBlank()) return defaultList
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val text = o.optString("text").trim()
                    if (text.isBlank()) null
                    else ReminderItem(
                        id = o.optString("id", "r$i"),
                        text = text,
                        done = o.optBoolean("done", false),
                    )
                }
            }.getOrDefault(defaultList)
        }

        fun encode(items: List<ReminderItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("done", item.done)
                })
            }
            return arr.toString()
        }
    }
}

data class UserSettings(
    val globalOpacity: Float = 0.94f,
    val globalCornerRadiusDp: Int = 28,
    val globalTintHex: String = "#174A52",
    val useDynamicColor: Boolean = true,
    val privacyMaskAll: Boolean = false,
    val frostImageUri: String? = null,
    val weatherCityName: String = "San Francisco",
    val weatherLat: Double = 37.7749,
    val weatherLon: Double = -122.4194,
    val autoWeatherLocation: Boolean = true,
    val weatherConditionCode: Int = 0,
    val weatherConditionLabel: String = "Clear sky",
    val weatherIsDay: Boolean = true,
    val weatherDetailJson: String = "",
    val allowContextToAi: Boolean = false,
    val onboardingDismissed: Boolean = false,
    val aiRequestsCount: Int = 0,
    val countdownTitle: String = "Weekly Reset",
    val countdownTargetDaysOffset: Int = 5,
    val countdownBaseEpochMs: Long = 0L,
    val waterGoalMl: Int = 2000,
    val stepsGoal: Int = 8000,
    val widgetPalette: String = "system",
    val widgetShapes: Map<String, String> = emptyMap(),
    val widgetColors: Map<String, String> = emptyMap(),
    val worldCityName: String = "London",
    val worldZoneId: String = "Europe/London",
    val timerRunning: Boolean = false,
    val timerStartedAtMs: Long = 0L,
    val timerAccumulatedMs: Long = 0L,
    val pomodoroTargetMin: Int = 25,
    val pomodoroSessions: Int = 1,
    val quoteIndex: Int = 0,
    val torchEnabled: Boolean = false,
    val compassHeadingDeg: Float = 0f,
    // Single-contact pinned widget slot
    val pinnedContactId: String = "",
    val pinnedContactName: String = "",
    val pinnedContactPhone: String = "",
    val pinnedContactInitials: String = "",
    // Photo frame URI (from zero-permission Android Photo Picker)
    val photoFrameUri: String? = null,
    // Daily note & reminders checklist
    val dailyNoteText: String = "Stay focused on what matters most today.",
    val remindersJson: String = "",
    val calendarDayOffset: Int = 0,
) {
    val reminders: List<ReminderItem>
        get() = ReminderItem.decode(remindersJson)

    fun shapeForWidget(glanceKind: String): String {
        widgetShapes[glanceKind]?.let { if (it.isNotBlank()) return it }
        return when (glanceKind) {
            "scallop_clock" -> "scallop"
            "stacked_clock" -> "cutout"
            "split_clock" -> "capsule"
            "day_clock_pill" -> "stadium"
            "world_clock" -> "squircle"
            "calendar_clock_combo" -> "rounded"
            "pebble_weather" -> "pebble"
            "wide_weather" -> "rounded"
            "uv_dial" -> "scallop"
            "sun_arc" -> "stadium"
            "clover_capture" -> "clover"
            "focus_timer" -> "cloud"
            "dot_matrix" -> "cookie"
            "device_rings" -> "rounded"
            "battery_pill" -> "stadium"
            "battery_storage" -> "squircle"
            "battery_blocks" -> "cutout"
            "people_contacts" -> "rounded"
            "single_contact" -> "circle"
            "now_playing" -> "squircle"
            "steps_ring" -> "circle"
            "calendar_countdown" -> "arch"
            "calendar_month_grid" -> "rounded"
            "calendar_tearoff" -> "dome"
            "calendar_three_day" -> "stadium"
            "screen_bubble" -> "teardrop"
            "battery_bubble" -> "cookie"
            "daily_quote" -> "pill"
            "daily_note" -> "slanted"
            "reminders_list" -> "rounded"
            "quick_toggles" -> "stadium"
            "photo_frame" -> "gem"
            "compass_tools" -> "burst"
            else -> "squircle"
        }
    }

    fun colorForWidget(glanceKind: String): String =
        widgetColors[glanceKind]?.takeIf { it.isNotBlank() } ?: "system"

    /** True if the stored weather label looks like raw coordinates (e.g. "Current (37.77, -122.42)"). */
    val hasRawCoordsCityName: Boolean
        get() = weatherCityName.startsWith("Current (") ||
            Regex("^-?\\d+\\.\\d+\\s*,\\s*-?\\d+\\.\\d+$").matches(weatherCityName.trim())
}

class AppPreferences(private val context: Context) {
    private object Keys {
        val OPACITY = floatPreferencesKey("global_opacity")
        val CORNER_DP = intPreferencesKey("global_corner_dp")
        val TINT_HEX = stringPreferencesKey("global_tint_hex")
        val DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val PRIVACY_MASK = booleanPreferencesKey("privacy_mask_all")
        val FROST_URI = stringPreferencesKey("frost_image_uri")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val AUTO_WEATHER_LOC = booleanPreferencesKey("auto_weather_location")
        val WEATHER_CODE = intPreferencesKey("weather_condition_code")
        val WEATHER_LABEL = stringPreferencesKey("weather_condition_label")
        val WEATHER_IS_DAY = booleanPreferencesKey("weather_is_day")
        val WEATHER_DETAIL_JSON = stringPreferencesKey("weather_detail_json")
        val ALLOW_CONTEXT_AI = booleanPreferencesKey("allow_context_ai")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
        val AI_COUNT = intPreferencesKey("ai_requests_count")
        val WATER_GOAL = intPreferencesKey("water_goal_ml")
        val STEPS_GOAL = intPreferencesKey("steps_goal")
        val COUNTDOWN_TITLE = stringPreferencesKey("countdown_title")
        val WIDGET_PALETTE = stringPreferencesKey("widget_palette")
        val WIDGET_SHAPES_MAP = stringPreferencesKey("widget_shapes_map")
        val WIDGET_COLORS_MAP = stringPreferencesKey("widget_colors_map")
        val WORLD_CITY = stringPreferencesKey("world_city")
        val WORLD_ZONE = stringPreferencesKey("world_zone")
        val TIMER_RUNNING = booleanPreferencesKey("timer_running")
        val TIMER_STARTED = longPreferencesKey("timer_started_ms")
        val TIMER_ACCUM = longPreferencesKey("timer_accum_ms")
        val POMODORO_MIN = intPreferencesKey("pomodoro_min")
        val POMODORO_SESSIONS = intPreferencesKey("pomodoro_sessions")
        val QUOTE_INDEX = intPreferencesKey("quote_index")
        val TORCH_ENABLED = booleanPreferencesKey("torch_enabled")
        val COMPASS_HEADING = floatPreferencesKey("compass_heading_deg")
        val PINNED_CONTACT_ID = stringPreferencesKey("pinned_contact_id")
        val PINNED_CONTACT_NAME = stringPreferencesKey("pinned_contact_name")
        val PINNED_CONTACT_PHONE = stringPreferencesKey("pinned_contact_phone")
        val PINNED_CONTACT_INITIALS = stringPreferencesKey("pinned_contact_initials")
        val PHOTO_FRAME_URI = stringPreferencesKey("photo_frame_uri")
        val DAILY_NOTE_TEXT = stringPreferencesKey("daily_note_text")
        val REMINDERS_JSON = stringPreferencesKey("reminders_json")
        val CAL_DAY_OFFSET = intPreferencesKey("calendar_day_offset")
        val COLOR_MIGRATION_SYS_V2 = booleanPreferencesKey("color_migration_sys_v2")
    }

    private fun decodeShapesMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    parts[0] to parts[1]
                } else null
            }.toMap()
    }

    private fun encodeShapesMap(map: Map<String, String>): String =
        map.entries.joinToString(";") { "${it.key}:${it.value}" }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            globalOpacity = prefs[Keys.OPACITY] ?: 0.94f,
            globalCornerRadiusDp = prefs[Keys.CORNER_DP] ?: 28,
            globalTintHex = prefs[Keys.TINT_HEX] ?: "#174A52",
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            privacyMaskAll = prefs[Keys.PRIVACY_MASK] ?: false,
            frostImageUri = prefs[Keys.FROST_URI],
            weatherCityName = prefs[Keys.WEATHER_CITY] ?: "San Francisco",
            weatherLat = prefs[Keys.WEATHER_LAT] ?: 37.7749,
            weatherLon = prefs[Keys.WEATHER_LON] ?: -122.4194,
            autoWeatherLocation = prefs[Keys.AUTO_WEATHER_LOC] ?: true,
            weatherConditionCode = prefs[Keys.WEATHER_CODE] ?: 0,
            weatherConditionLabel = prefs[Keys.WEATHER_LABEL] ?: "Clear sky",
            weatherIsDay = prefs[Keys.WEATHER_IS_DAY] ?: true,
            weatherDetailJson = prefs[Keys.WEATHER_DETAIL_JSON] ?: "",
            allowContextToAi = prefs[Keys.ALLOW_CONTEXT_AI] ?: false,
            onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
            aiRequestsCount = prefs[Keys.AI_COUNT] ?: 0,
            waterGoalMl = prefs[Keys.WATER_GOAL] ?: 2000,
            stepsGoal = prefs[Keys.STEPS_GOAL] ?: 8000,
            countdownTitle = prefs[Keys.COUNTDOWN_TITLE] ?: "Weekly Reset",
            widgetPalette = prefs[Keys.WIDGET_PALETTE] ?: "system",
            widgetShapes = decodeShapesMap(prefs[Keys.WIDGET_SHAPES_MAP]),
            widgetColors = decodeShapesMap(prefs[Keys.WIDGET_COLORS_MAP]),
            worldCityName = prefs[Keys.WORLD_CITY] ?: "London",
            worldZoneId = prefs[Keys.WORLD_ZONE] ?: "Europe/London",
            timerRunning = prefs[Keys.TIMER_RUNNING] ?: false,
            timerStartedAtMs = prefs[Keys.TIMER_STARTED] ?: 0L,
            timerAccumulatedMs = prefs[Keys.TIMER_ACCUM] ?: 0L,
            pomodoroTargetMin = prefs[Keys.POMODORO_MIN] ?: 25,
            pomodoroSessions = prefs[Keys.POMODORO_SESSIONS] ?: 1,
            quoteIndex = prefs[Keys.QUOTE_INDEX] ?: 0,
            torchEnabled = prefs[Keys.TORCH_ENABLED] ?: false,
            compassHeadingDeg = prefs[Keys.COMPASS_HEADING] ?: 0f,
            pinnedContactId = prefs[Keys.PINNED_CONTACT_ID] ?: "",
            pinnedContactName = prefs[Keys.PINNED_CONTACT_NAME] ?: "",
            pinnedContactPhone = prefs[Keys.PINNED_CONTACT_PHONE] ?: "",
            pinnedContactInitials = prefs[Keys.PINNED_CONTACT_INITIALS] ?: "",
            photoFrameUri = prefs[Keys.PHOTO_FRAME_URI],
            dailyNoteText = prefs[Keys.DAILY_NOTE_TEXT] ?: "Stay focused on what matters most today.",
            remindersJson = prefs[Keys.REMINDERS_JSON] ?: "",
            calendarDayOffset = prefs[Keys.CAL_DAY_OFFSET] ?: 0,
        )
    }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setWidgetPalette(palette: String) {
        context.dataStore.edit { it[Keys.WIDGET_PALETTE] = palette }
    }

    suspend fun setWidgetShape(glanceKind: String, shapeId: String) {
        context.dataStore.edit { prefs ->
            val currentMap = decodeShapesMap(prefs[Keys.WIDGET_SHAPES_MAP]).toMutableMap()
            currentMap[glanceKind] = shapeId
            prefs[Keys.WIDGET_SHAPES_MAP] = encodeShapesMap(currentMap)
        }
    }

    suspend fun setAllWidgetsShape(shapeId: String) {
        val allKinds = listOf(
            "scallop_clock", "stacked_clock", "split_clock", "day_clock_pill",
            "pebble_weather", "wide_weather", "uv_dial", "sun_arc",
            "clover_capture", "focus_timer", "world_clock", "calendar_clock_combo",
            "dot_matrix", "device_rings", "battery_pill", "battery_storage", "battery_blocks",
            "people_contacts", "single_contact", "now_playing", "steps_ring",
            "calendar_countdown", "calendar_tearoff", "calendar_three_day",
            "screen_bubble", "battery_bubble", "daily_quote", "daily_note",
            "reminders_list", "quick_toggles", "photo_frame", "compass_tools",
        )
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_SHAPES_MAP] = encodeShapesMap(allKinds.associateWith { shapeId })
        }
    }

    suspend fun setWidgetColor(glanceKind: String, paletteId: String) {
        context.dataStore.edit { prefs ->
            val currentMap = decodeShapesMap(prefs[Keys.WIDGET_COLORS_MAP]).toMutableMap()
            if (paletteId.isBlank() || paletteId.equals("system", ignoreCase = true)) {
                currentMap.remove(glanceKind)
            } else {
                currentMap[glanceKind] = paletteId.lowercase()
            }
            prefs[Keys.WIDGET_COLORS_MAP] = encodeShapesMap(currentMap)
        }
    }

    suspend fun resetAllWidgetColors() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.WIDGET_COLORS_MAP)
            prefs[Keys.WIDGET_PALETTE] = "system"
        }
    }

    /**
     * One-time upgrade migration so stale dark/custom overrides reset to System Wallpaper colors.
     * Returns true if the migration actually ran on this launch.
     */
    suspend fun runOneTimeSystemColorReset(): Boolean {
        var didRun = false
        context.dataStore.edit { prefs ->
            if (prefs[Keys.COLOR_MIGRATION_SYS_V2] != true) {
                prefs.remove(Keys.WIDGET_COLORS_MAP)
                prefs[Keys.WIDGET_PALETTE] = "system"
                prefs[Keys.COLOR_MIGRATION_SYS_V2] = true
                didRun = true
            }
        }
        return didRun
    }

    @androidx.annotation.VisibleForTesting
    internal suspend fun clearColorMigrationFlagForTest() {
        context.dataStore.edit { it.remove(Keys.COLOR_MIGRATION_SYS_V2) }
    }

    suspend fun setWorldCity(city: String, zoneId: String) {
        context.dataStore.edit {
            it[Keys.WORLD_CITY] = city
            it[Keys.WORLD_ZONE] = zoneId
        }
    }

    suspend fun toggleFocusTimer() {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val running = prefs[Keys.TIMER_RUNNING] ?: false
            if (running) {
                val started = prefs[Keys.TIMER_STARTED] ?: now
                val accum = (prefs[Keys.TIMER_ACCUM] ?: 0L) + (now - started).coerceAtLeast(0L)
                prefs[Keys.TIMER_RUNNING] = false
                prefs[Keys.TIMER_STARTED] = 0L
                prefs[Keys.TIMER_ACCUM] = accum
            } else {
                prefs[Keys.TIMER_RUNNING] = true
                prefs[Keys.TIMER_STARTED] = now
            }
        }
    }

    suspend fun resetFocusTimer(incrementSession: Boolean = false) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TIMER_RUNNING] = false
            prefs[Keys.TIMER_STARTED] = 0L
            prefs[Keys.TIMER_ACCUM] = 0L
            if (incrementSession) {
                prefs[Keys.POMODORO_SESSIONS] = (prefs[Keys.POMODORO_SESSIONS] ?: 1) + 1
            }
        }
    }

    suspend fun setPomodoroTarget(minutes: Int) {
        context.dataStore.edit { it[Keys.POMODORO_MIN] = minutes.coerceIn(5, 90) }
    }

    suspend fun nextQuote(maxCount: Int) {
        context.dataStore.edit { prefs ->
            val currentIdx = prefs[Keys.QUOTE_INDEX] ?: 0
            prefs[Keys.QUOTE_INDEX] = (currentIdx + 1) % maxCount.coerceAtLeast(1)
        }
    }

    suspend fun setTorchEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TORCH_ENABLED] = enabled }
    }

    suspend fun setCompassHeading(degrees: Float) {
        val norm = ((degrees % 360f) + 360f) % 360f
        context.dataStore.edit { it[Keys.COMPASS_HEADING] = norm }
    }

    suspend fun setPinnedContact(id: String, name: String, phone: String, initials: String) {
        context.dataStore.edit {
            it[Keys.PINNED_CONTACT_ID] = id
            it[Keys.PINNED_CONTACT_NAME] = name
            it[Keys.PINNED_CONTACT_PHONE] = phone
            it[Keys.PINNED_CONTACT_INITIALS] = initials
        }
    }

    suspend fun setPhotoFrameUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.PHOTO_FRAME_URI)
            else prefs[Keys.PHOTO_FRAME_URI] = uri
        }
    }

    suspend fun setDailyNote(text: String) {
        context.dataStore.edit { it[Keys.DAILY_NOTE_TEXT] = text.take(180) }
    }

    suspend fun setReminders(items: List<ReminderItem>) {
        context.dataStore.edit { it[Keys.REMINDERS_JSON] = ReminderItem.encode(items) }
    }

    suspend fun toggleReminder(id: String) {
        context.dataStore.edit { prefs ->
            val list = ReminderItem.decode(prefs[Keys.REMINDERS_JSON]).map {
                if (it.id == id) it.copy(done = !it.done) else it
            }
            prefs[Keys.REMINDERS_JSON] = ReminderItem.encode(list)
        }
    }

    suspend fun stepCalendarOffset(delta: Int) {
        context.dataStore.edit { prefs ->
            val next = ((prefs[Keys.CAL_DAY_OFFSET] ?: 0) + delta).coerceIn(-30, 30)
            prefs[Keys.CAL_DAY_OFFSET] = next
        }
    }

    suspend fun updateAppearance(
        opacity: Float? = null,
        cornerRadiusDp: Int? = null,
        tintHex: String? = null,
        useDynamicColor: Boolean? = null,
        privacyMaskAll: Boolean? = null,
    ) {
        context.dataStore.edit { prefs ->
            opacity?.let { prefs[Keys.OPACITY] = it.coerceIn(0.35f, 1.0f) }
            cornerRadiusDp?.let { prefs[Keys.CORNER_DP] = it.coerceIn(8, 36) }
            tintHex?.let { prefs[Keys.TINT_HEX] = it }
            useDynamicColor?.let { prefs[Keys.DYNAMIC_COLOR] = it }
            privacyMaskAll?.let { prefs[Keys.PRIVACY_MASK] = it }
        }
    }

    suspend fun setFrostImageUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.FROST_URI)
            else prefs[Keys.FROST_URI] = uri
        }
    }

    suspend fun setWeatherLocation(city: String, lat: Double, lon: Double, autoTrack: Boolean? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEATHER_CITY] = city
            prefs[Keys.WEATHER_LAT] = lat
            prefs[Keys.WEATHER_LON] = lon
            autoTrack?.let { prefs[Keys.AUTO_WEATHER_LOC] = it }
        }
    }

    suspend fun setAutoWeatherLocation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_WEATHER_LOC] = enabled }
    }

    suspend fun setWeatherCondition(code: Int, label: String, isDay: Boolean = true, detailJson: String? = null) {
        context.dataStore.edit {
            it[Keys.WEATHER_CODE] = code
            it[Keys.WEATHER_LABEL] = label
            it[Keys.WEATHER_IS_DAY] = isDay
            if (detailJson != null) {
                it[Keys.WEATHER_DETAIL_JSON] = detailJson
            }
        }
    }

    suspend fun setAllowContextToAi(allowed: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.ALLOW_CONTEXT_AI] = allowed }
    }

    suspend fun dismissOnboarding() {
        context.dataStore.edit { prefs -> prefs[Keys.ONBOARDING_DISMISSED] = true }
    }

    suspend fun incrementAiCount() {
        context.dataStore.edit { prefs ->
            prefs[Keys.AI_COUNT] = (prefs[Keys.AI_COUNT] ?: 0) + 1
        }
    }

    suspend fun setGoals(waterGoalMl: Int, stepsGoal: Int, countdownTitle: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WATER_GOAL] = waterGoalMl.coerceIn(500, 6000)
            prefs[Keys.STEPS_GOAL] = stepsGoal.coerceIn(1000, 30000)
            prefs[Keys.COUNTDOWN_TITLE] = countdownTitle.ifBlank { "Weekly Reset" }.take(32)
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
