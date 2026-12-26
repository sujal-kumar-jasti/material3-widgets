package com.example.widgets

import com.example.R

/**
 * Single source of truth for all home-screen widget providers.
 * Adding a new widget later takes 1 layout + 1 renderer + 1 descriptor line here.
 */
object WidgetRegistry {
    val all: List<WidgetDescriptor> by lazy {
        listOf(
            // --- Clocks & Weather (already pure native layouts) ---
            WidgetDescriptor(
                id = "scallop_clock",
                providerClass = NativeAnalogClockProvider::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK),
                defaultShapeId = "scallop",
                buildInstant = { ctx -> NativeWidgetUpdater.buildAnalogViews(ctx, "system", "scallop") },
                buildViews = { rc -> NativeWidgetUpdater.buildAnalogViews(rc.context, rc.paletteIdFor("scallop_clock"), rc.shapeFor("scallop_clock", "scallop")) },
            ),
            WidgetDescriptor(
                id = "scallop_clock",
                providerClass = ScallopedClockWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK),
                defaultShapeId = "scallop",
                buildInstant = { ctx -> NativeWidgetUpdater.buildAnalogViews(ctx, "system", "scallop") },
                buildViews = { rc -> NativeWidgetUpdater.buildAnalogViews(rc.context, rc.paletteIdFor("scallop_clock"), rc.shapeFor("scallop_clock", "scallop")) },
            ),
            WidgetDescriptor(
                id = "stacked_clock",
                providerClass = NativeStackedClockProvider::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK),
                defaultShapeId = "pill",
                buildInstant = { ctx -> NativeWidgetUpdater.buildStackedViews(ctx, "system", "pill") },
                buildViews = { rc -> NativeWidgetUpdater.buildStackedViews(rc.context, rc.paletteIdFor("stacked_clock"), rc.shapeFor("stacked_clock", "pill")) },
            ),
            WidgetDescriptor(
                id = "stacked_clock",
                providerClass = StackedClockWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK),
                defaultShapeId = "pill",
                buildInstant = { ctx -> NativeWidgetUpdater.buildStackedViews(ctx, "system", "pill") },
                buildViews = { rc -> NativeWidgetUpdater.buildStackedViews(rc.context, rc.paletteIdFor("stacked_clock"), rc.shapeFor("stacked_clock", "pill")) },
            ),
            WidgetDescriptor(
                id = "split_clock",
                providerClass = NativeSplitClockProvider::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK),
                defaultShapeId = "stadium",
                isWide = true,
                buildInstant = { ctx -> NativeWidgetUpdater.buildSplitViews(ctx, "system", "stadium") },
                buildViews = { rc -> NativeWidgetUpdater.buildSplitViews(rc.context, rc.paletteIdFor("split_clock"), rc.shapeFor("split_clock", "stadium")) },
            ),
            WidgetDescriptor(
                id = "day_clock_pill",
                providerClass = NativeDayClockPillProvider::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK, WidgetSyncCategory.CALENDAR),
                defaultShapeId = "stadium",
                isWide = true,
                buildInstant = { ctx -> NativeWidgetUpdater.buildDayPillViews(ctx, "system", "stadium") },
                buildViews = { rc -> NativeWidgetUpdater.buildDayPillViews(rc.context, rc.paletteIdFor("day_clock_pill"), rc.shapeFor("day_clock_pill", "stadium")) },
            ),
            WidgetDescriptor(
                id = "world_clock",
                providerClass = NativeWorldClockProvider::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> NativeWidgetUpdater.buildWorldViews(ctx, "system", "squircle") },
                buildViews = { rc -> NativeWidgetUpdater.buildWorldViews(rc.context, rc.paletteIdFor("world_clock"), rc.shapeFor("world_clock", "squircle")) },
            ),
            WidgetDescriptor(
                id = "world_clock",
                providerClass = WorldClockWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> NativeWidgetUpdater.buildWorldViews(ctx, "system", "squircle") },
                buildViews = { rc -> NativeWidgetUpdater.buildWorldViews(rc.context, rc.paletteIdFor("world_clock"), rc.shapeFor("world_clock", "squircle")) },
            ),
            WidgetDescriptor(
                id = "focus_timer",
                providerClass = NativePomodoroProvider::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK, WidgetSyncCategory.PERSONAL),
                defaultShapeId = "circle",
                buildInstant = { ctx -> NativeWidgetUpdater.buildPomodoroViews(ctx, "system", "circle", false, 0L, 0L, 1) },
                buildViews = { rc ->
                    NativeWidgetUpdater.buildPomodoroViews(
                        rc.context, rc.paletteIdFor("focus_timer"), rc.shapeFor("focus_timer", "circle"),
                        rc.settings.timerRunning, rc.settings.timerStartedAtMs,
                        rc.settings.timerAccumulatedMs, rc.settings.pomodoroSessions,
                    )
                },
            ),
            WidgetDescriptor(
                id = "focus_timer",
                providerClass = FocusTimerWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK, WidgetSyncCategory.PERSONAL),
                defaultShapeId = "circle",
                buildInstant = { ctx -> NativeWidgetUpdater.buildPomodoroViews(ctx, "system", "circle", false, 0L, 0L, 1) },
                buildViews = { rc ->
                    NativeWidgetUpdater.buildPomodoroViews(
                        rc.context, rc.paletteIdFor("focus_timer"), rc.shapeFor("focus_timer", "circle"),
                        rc.settings.timerRunning, rc.settings.timerStartedAtMs,
                        rc.settings.timerAccumulatedMs, rc.settings.pomodoroSessions,
                    )
                },
            ),
            WidgetDescriptor(
                id = "calendar_clock_combo",
                providerClass = NativeCalendarClockComboProvider::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK, WidgetSyncCategory.CALENDAR),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> NativeWidgetUpdater.buildCalendarComboViews(ctx, "system", "squircle", emptySet()) },
                buildViews = { rc ->
                    NativeWidgetUpdater.buildCalendarComboViews(
                        rc.context, rc.paletteIdFor("calendar_clock_combo"),
                        rc.shapeFor("calendar_clock_combo", "squircle"), rc.eventDays,
                    )
                },
            ),
            WidgetDescriptor(
                id = "pebble_weather",
                providerClass = PebbleWeatherWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.WEATHER),
                defaultShapeId = "pebble",
                buildInstant = { ctx -> NativeWidgetUpdater.buildPebbleWeatherViews(ctx, "system", "pebble", "—", "Local", "", 0, true) },
                buildViews = { rc ->
                    val temp = rc.bindings["weather.temperature"]?.displayValue?.replace("C", "") ?: "—"
                    val rawCity = rc.settings.weatherCityName
                    val safeCity = if (rawCity.startsWith("Current (")) "Updating…" else rawCity.substringBefore(',')
                    NativeWidgetUpdater.buildPebbleWeatherViews(
                        rc.context, rc.paletteIdFor("pebble_weather"), rc.shapeFor("pebble_weather", "pebble"),
                        temp, safeCity, rc.settings.weatherConditionLabel,
                        rc.settings.weatherConditionCode, rc.settings.weatherIsDay,
                    )
                },
            ),

            // --- Migrated Native Widgets (formerly Glance) ---
            WidgetDescriptor(
                id = "clover_capture",
                providerClass = CloverCaptureWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.PERSONAL),
                defaultShapeId = "clover",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_clover_hub, R.id.clover_bg, "clover") },
                buildViews = WidgetRenderers::cloverCapture,
            ),
            WidgetDescriptor(
                id = "dot_matrix",
                providerClass = DotMatrixWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.DEVICE, WidgetSyncCategory.PERSONAL),
                defaultShapeId = "cookie",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "cookie") },
                buildViews = WidgetRenderers::dotMatrix,
            ),
            WidgetDescriptor(
                id = "people_contacts",
                providerClass = PeopleContactsWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CONTACTS),
                defaultShapeId = "rounded",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_people_strip, R.id.people_bg, "rounded", isWide = true) },
                buildViews = WidgetRenderers::peopleContacts,
            ),
            WidgetDescriptor(
                id = "now_playing",
                providerClass = NowPlayingWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.MEDIA),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_now_playing, R.id.np_bg, "squircle", isWide = true) },
                buildViews = WidgetRenderers::nowPlaying,
            ),
            WidgetDescriptor(
                id = "steps_ring",
                providerClass = StepsRingWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.HEALTH),
                defaultShapeId = "circle",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "circle") },
                buildViews = WidgetRenderers::stepsRing,
            ),
            WidgetDescriptor(
                id = "calendar_countdown",
                providerClass = CalendarCountdownWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CALENDAR),
                defaultShapeId = "arch",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "arch") },
                buildViews = WidgetRenderers::calendarCountdown,
            ),
            WidgetDescriptor(
                id = "screen_bubble",
                providerClass = ScreenBubbleWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.USAGE),
                defaultShapeId = "teardrop",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_liquid_bubble, R.id.shape_bg, "teardrop") },
                buildViews = WidgetRenderers::screenBubble,
            ),
            WidgetDescriptor(
                id = "battery_bubble",
                providerClass = BatteryBubbleWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.DEVICE),
                defaultShapeId = "cookie",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_liquid_bubble, R.id.shape_bg, "cookie") },
                buildViews = WidgetRenderers::batteryBubble,
            ),
            WidgetDescriptor(
                id = "daily_quote",
                providerClass = DailyQuoteWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.PERSONAL),
                defaultShapeId = "pill",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "pill") },
                buildViews = WidgetRenderers::dailyQuote,
            ),
            WidgetDescriptor(
                id = "compass_tools",
                providerClass = CompassToolsWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.TOOLS),
                defaultShapeId = "burst",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_compass_tools, R.id.shape_bg, "burst") },
                buildViews = WidgetRenderers::compassTools,
            ),
            WidgetDescriptor(
                id = "morning",
                providerClass = MorningDashboardWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CLOCK, WidgetSyncCategory.WEATHER, WidgetSyncCategory.DEVICE, WidgetSyncCategory.CALENDAR, WidgetSyncCategory.HEALTH),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_morning, R.id.morn_bg, "squircle", isWide = true) },
                buildViews = WidgetRenderers::morningDashboard,
            ),
            WidgetDescriptor(
                id = "compact",
                providerClass = CompactStatWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.DEVICE, WidgetSyncCategory.WEATHER),
                defaultShapeId = "squircle",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_compact, R.id.cmp_bg, "squircle") },
                buildViews = WidgetRenderers::compactStat,
            ),
            WidgetDescriptor(
                id = "quick_log",
                providerClass = QuickLogWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.PERSONAL, WidgetSyncCategory.HEALTH),
                defaultShapeId = "squircle",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_quick_log, R.id.ql_bg, "squircle") },
                buildViews = WidgetRenderers::quickLog,
            ),
            WidgetDescriptor(
                id = "agenda",
                providerClass = AgendaWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CALENDAR),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_agenda, R.id.ag_bg, "squircle", isWide = true) },
                buildViews = WidgetRenderers::agenda,
            ),
            WidgetDescriptor(
                id = "wide_weather",
                providerClass = WideWeatherWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.WEATHER),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_wide_weather, R.id.ww_bg, "squircle", isWide = true) },
                buildViews = WidgetRenderers::wideWeather,
            ),
            WidgetDescriptor(
                id = "uv_dial",
                providerClass = UvDialWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.WEATHER),
                defaultShapeId = "scallop",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "scallop") },
                buildViews = WidgetRenderers::uvDial,
            ),
            WidgetDescriptor(
                id = "sun_arc",
                providerClass = SunArcWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.WEATHER),
                defaultShapeId = "stadium",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_wide_canvas, R.id.wide_bg, "stadium", isWide = true) },
                buildViews = WidgetRenderers::sunArc,
            ),
            WidgetDescriptor(
                id = "device_rings",
                providerClass = DeviceRingsWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.DEVICE),
                defaultShapeId = "squircle",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_wide_canvas, R.id.wide_bg, "squircle", isWide = true) },
                buildViews = WidgetRenderers::deviceRings,
            ),
            WidgetDescriptor(
                id = "battery_pill",
                providerClass = BatteryPillWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.DEVICE),
                defaultShapeId = "stadium",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_battery_pill, R.id.bp_bg, "stadium", isWide = true) },
                buildViews = WidgetRenderers::batteryPill,
            ),
            WidgetDescriptor(
                id = "battery_blocks",
                providerClass = BatteryBlocksWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.DEVICE),
                defaultShapeId = "cutout",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "cutout") },
                buildViews = WidgetRenderers::batteryBlocks,
            ),
            WidgetDescriptor(
                id = "single_contact",
                providerClass = SingleContactWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CONTACTS),
                defaultShapeId = "circle",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_single_contact, R.id.contact_bg, "circle") },
                buildViews = WidgetRenderers::singleContact,
            ),
            WidgetDescriptor(
                id = "calendar_tearoff",
                providerClass = CalendarTearOffWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CALENDAR, WidgetSyncCategory.CLOCK),
                defaultShapeId = "dome",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "dome") },
                buildViews = WidgetRenderers::calendarTearOff,
            ),
            WidgetDescriptor(
                id = "calendar_three_day",
                providerClass = CalendarThreeDayWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.CALENDAR),
                defaultShapeId = "stadium",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_three_day, R.id.td_bg, "stadium", isWide = true) },
                buildViews = WidgetRenderers::calendarThreeDay,
            ),
            WidgetDescriptor(
                id = "reminders_list",
                providerClass = RemindersListWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.PERSONAL),
                defaultShapeId = "squircle",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_reminders, R.id.rem_bg, "squircle") },
                buildViews = WidgetRenderers::remindersList,
            ),
            WidgetDescriptor(
                id = "daily_note",
                providerClass = DailyNoteWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.PERSONAL),
                defaultShapeId = "squircle",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_daily_note, R.id.dn_bg, "squircle") },
                buildViews = WidgetRenderers::dailyNote,
            ),
            WidgetDescriptor(
                id = "quick_toggles",
                providerClass = QuickTogglesWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.TOOLS),
                defaultShapeId = "stadium",
                isWide = true,
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_quick_toggles, R.id.qt_bg, "stadium", isWide = true) },
                buildViews = WidgetRenderers::quickToggles,
            ),
            WidgetDescriptor(
                id = "photo_frame",
                providerClass = PhotoFrameWidgetReceiver::class.java,
                categories = setOf(WidgetSyncCategory.PERSONAL),
                defaultShapeId = "gem",
                buildInstant = { ctx -> WidgetRenderers.instantPlaceholder(ctx, R.layout.widget_native_shape_canvas, R.id.shape_bg, "gem") },
                buildViews = WidgetRenderers::photoFrame,
            ),
        )
    }

    private val mapByClass: Map<Class<*>, WidgetDescriptor> by lazy {
        all.associateBy { it.providerClass }
    }

    fun byClass(cls: Class<*>): WidgetDescriptor? = mapByClass[cls]
}
