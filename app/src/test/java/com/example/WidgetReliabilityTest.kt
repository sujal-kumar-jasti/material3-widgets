package com.example

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import org.xmlpull.v1.XmlPullParser
import com.example.connectors.CompassTorchManager
import com.example.connectors.DeviceStatsConnector
import com.example.connectors.UsageStatsConnector
import com.example.widgets.NativeWidgetUpdater
import com.example.widgets.WidgetColorTokens
import com.example.widgets.shapeDrawableRes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetReliabilityTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext<Application>()

    @After
    fun tearDown() {
        DeviceStatsConnector.clearChargingHint()
    }

    @Test
    fun `all native clock and weather RemoteViews inflate cleanly in system and custom palettes`() {
        val parent = FrameLayout(context)
        val palettes = listOf("system", "pastel", "plum")
        for (palette in palettes) {
            val analog = NativeWidgetUpdater.buildAnalogViews(context, palette, "scallop")
            assertNotNull("AnalogClock inflated ($palette)", analog.apply(context, parent))

            val stacked = NativeWidgetUpdater.buildStackedViews(context, palette, "pill")
            assertNotNull("StackedClock inflated ($palette)", stacked.apply(context, parent))

            val split = NativeWidgetUpdater.buildSplitViews(context, palette, "stadium")
            assertNotNull("SplitClock inflated ($palette)", split.apply(context, parent))

            val dayPill = NativeWidgetUpdater.buildDayPillViews(context, palette, "stadium")
            assertNotNull("DayClockPill inflated ($palette)", dayPill.apply(context, parent))

            val world = NativeWidgetUpdater.buildWorldViews(context, palette, "squircle")
            assertNotNull("WorldClock inflated ($palette)", world.apply(context, parent))

            val pomo = NativeWidgetUpdater.buildPomodoroViews(context, palette, "circle", true, 1000L, 5000L, 2)
            assertNotNull("Pomodoro inflated ($palette)", pomo.apply(context, parent))

            val combo = NativeWidgetUpdater.buildCalendarComboViews(context, palette, "squircle", setOf(1, 15, 25))
            assertNotNull("CalendarCombo inflated ($palette)", combo.apply(context, parent))

            val weather = NativeWidgetUpdater.buildPebbleWeatherViews(context, palette, "pebble", "22°", "Tokyo", "Clear", 0, true)
            assertNotNull("PebbleWeather inflated ($palette)", weather.apply(context, parent))
        }
    }

    @Test
    fun `all registered widget providers have initialLayout and zero updatePeriodMillis`() {
        val pm = context.packageManager
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName)
        val receivers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryBroadcastReceivers(intent, PackageManager.GET_META_DATA)
        }
        assertTrue("Expected registered widget providers", receivers.isNotEmpty())
        val androidNs = "http://schemas.android.com/apk/res/android"
        for (ri in receivers) {
            val activityInfo = ri.activityInfo
            val parser = activityInfo.loadXmlMetaData(pm, AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            assertNotNull("Provider ${activityInfo.name} missing appwidget-provider metadata", parser)
            parser.use { p ->
                var foundRoot = false
                var initialLayout = 0
                var updatePeriodMillis = -1
                var event = p.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && p.name == "appwidget-provider") {
                        foundRoot = true
                        initialLayout = p.getAttributeResourceValue(androidNs, "initialLayout", 0)
                        updatePeriodMillis = p.getAttributeIntValue(androidNs, "updatePeriodMillis", -1)
                        break
                    }
                    event = p.next()
                }
                assertTrue("Provider ${activityInfo.name} missing <appwidget-provider> root tag", foundRoot)
                assertTrue(
                    "Provider ${activityInfo.name} missing initialLayout",
                    initialLayout != 0,
                )
                assertEquals(
                    "Provider ${activityInfo.name} should use event/WorkManager sync (updatePeriodMillis=0)",
                    0,
                    updatePeriodMillis,
                )
            }
        }
    }

    @Test
    fun `all clock hands, blank dial, and organic shape drawables load cleanly`() {
        val clockDrawables = listOf(
            R.drawable.ic_clock_dial_blank,
            R.drawable.ic_clock_hand_hour,
            R.drawable.ic_clock_hand_minute,
            R.drawable.ic_clock_hand_second,
        )
        for (resId in clockDrawables) {
            assertNotNull("Drawable $resId must load", ContextCompat.getDrawable(context, resId))
        }

        val shapes = listOf(
            "scallop", "cloud", "pebble", "clover", "cookie", "burst", "arch", "dome",
            "squircle", "pill", "stadium", "capsule", "circle", "gem", "slanted",
            "teardrop", "triangle", "hexagon", "cutout", "rounded",
        )
        for (s in shapes) {
            val res = shapeDrawableRes(s, isWide = false)
            assertNotNull("Shape $s must load", ContextCompat.getDrawable(context, res))
        }
        val wideShapes = listOf("pill", "stadium", "capsule", "rounded", "squircle")
        for (s in wideShapes) {
            val res = shapeDrawableRes(s, isWide = true)
            assertNotNull("Wide shape $s must load", ContextCompat.getDrawable(context, res))
        }
    }

    @Test
    fun `charging hint overrides stale sticky AC charging state after unplug`() {
        val connector = DeviceStatsConnector(context)
        val staleChargingIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 82)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_TEMPERATURE, 310)
        }

        // Before hint: reports charging
        val before = connector.readTelemetry(batteryIntentOverride = staleChargingIntent)
        assertTrue("Expected charging before unplug hint", before.isCharging)
        assertEquals(82, before.batteryPct)

        // Immediately after ACTION_POWER_DISCONNECTED: hint overrides stale sticky intent
        DeviceStatsConnector.setChargingHint(false)
        val afterUnplug = connector.readTelemetry(batteryIntentOverride = staleChargingIntent)
        assertFalse("Expected discharging immediately after unplug hint", afterUnplug.isCharging)

        // After TTL expires, falls back to OS intent
        val expiredCheck = DeviceStatsConnector.resolveChargingState(
            plugged = BatteryManager.BATTERY_PLUGGED_AC,
            status = BatteryManager.BATTERY_STATUS_CHARGING,
            bmIsCharging = true,
            nowMs = System.currentTimeMillis() + DeviceStatsConnector.CHARGING_HINT_TTL_MS + 100L,
        )
        assertTrue("Expected expired hint to fall back to OS charging state", expiredCheck)

        // Clearing hint restores OS state immediately
        DeviceStatsConnector.setChargingHint(true)
        assertTrue(
            DeviceStatsConnector.resolveChargingState(
                plugged = 0,
                status = BatteryManager.BATTERY_STATUS_DISCHARGING,
                bmIsCharging = false,
            ),
        )
        DeviceStatsConnector.clearChargingHint()
        assertFalse(
            DeviceStatsConnector.resolveChargingState(
                plugged = 0,
                status = BatteryManager.BATTERY_STATUS_DISCHARGING,
                bmIsCharging = false,
            ),
        )
    }

    @Test
    fun `usage stats default blocklist excludes launchers and OS chrome while keeping user apps`() {
        val excluded = UsageStatsConnector.DEFAULT_EXCLUDED_PACKAGES
        assertTrue(excluded.contains("android"))
        assertTrue(excluded.contains("com.android.systemui"))
        assertTrue(excluded.contains("com.google.android.apps.nexuslauncher"))
        assertTrue(excluded.contains("com.android.launcher3"))
        assertTrue(excluded.contains("com.sec.android.app.launcher"))
        assertTrue(excluded.contains("com.google.android.permissioncontroller"))
        assertTrue(excluded.contains("com.google.android.packageinstaller"))
        assertTrue(excluded.contains("com.google.android.healthconnect.controller"))
        assertTrue(excluded.contains("com.google.android.apps.wellbeing"))
        assertTrue(excluded.contains("com.google.android.gms"))

        // User-facing apps must NOT be blocked
        assertFalse(excluded.contains("com.instagram.android"))
        assertFalse(excluded.contains("com.google.android.youtube"))
        assertFalse(excluded.contains("com.whatsapp"))
        assertFalse(excluded.contains("com.android.vending"))
    }

    @Test
    fun `compass rotation vector clamping handles 3, 4, and 5 elements safely`() {
        val rotMatrix = FloatArray(9)
        CompassTorchManager.safeRotationMatrixFromVector(rotMatrix, floatArrayOf(0f, 0f, 0f))
        CompassTorchManager.safeRotationMatrixFromVector(rotMatrix, floatArrayOf(0f, 0f, 0f, 1f))
        CompassTorchManager.safeRotationMatrixFromVector(rotMatrix, floatArrayOf(0f, 0f, 0.7f, 0.7f, 0.1f))

        assertEquals("N", CompassTorchManager.cardinalDirection(0f))
        assertEquals("N", CompassTorchManager.cardinalDirection(359f))
        assertEquals("NE", CompassTorchManager.cardinalDirection(45f))
        assertEquals("E", CompassTorchManager.cardinalDirection(90f))
        assertEquals("S", CompassTorchManager.cardinalDirection(180f))
        assertEquals("W", CompassTorchManager.cardinalDirection(270f))
        assertEquals("W", CompassTorchManager.cardinalDirection(-90f))
    }

    @Test
    fun `widget color tokens return system resources for system mode and explicit colors for custom palettes`() {
        val sys = WidgetColorTokens.resolve("system", context)
        assertTrue("system must resolve to live resource-backed tokens", sys.isSystem)

        val defaultSys = WidgetColorTokens.resolve(null, context)
        assertTrue("null must default to live system tokens", defaultSys.isSystem)

        val pastel = WidgetColorTokens.resolve("pastel", context)
        assertFalse("pastel must use explicit custom colors", pastel.isSystem)

        val plum = WidgetColorTokens.resolve("plum", context)
        assertFalse("plum must use explicit custom colors", plum.isSystem)
    }

    @Test
    fun `every manifest widget provider is registered in WidgetRegistry and inflates cleanly across shapes and palettes`() {
        val pm = context.packageManager
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName)
        val receivers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryBroadcastReceivers(intent, PackageManager.GET_META_DATA)
        }
        assertTrue("Expected manifest widget providers", receivers.size >= 27)
        val parent = FrameLayout(context)
        val shapes = listOf("clover", "burst", "gem", "triangle", "teardrop", "scallop", "pebble", "cookie", "squircle")
        val palettes = listOf("system", "pastel", "plum")
        val baseSettings = com.example.data.local.UserSettings()

        for (ri in receivers) {
            val cls = Class.forName(ri.activityInfo.name)
            val desc = com.example.widgets.WidgetRegistry.byClass(cls)
            assertNotNull("Provider ${ri.activityInfo.name} must be registered in WidgetRegistry", desc)
            assertNotNull("Instant RemoteViews failed for ${ri.activityInfo.name}", desc!!.buildInstant(context).apply(context, parent))
            assertTrue("Provider ${ri.activityInfo.name} must declare at least 1 sync category", desc.categories.isNotEmpty())

            for (palette in palettes) {
                val shape = shapes[ri.activityInfo.name.hashCode().and(0x7fffffff) % shapes.size]
                val s = baseSettings.copy(
                    widgetPalette = palette,
                    widgetColors = mapOf(desc.id to palette),
                    widgetShapes = mapOf(desc.id to shape),
                )
                val rc = com.example.widgets.WidgetRenderContext(
                    context = context,
                    settings = s,
                    bindings = emptyMap(),
                    telemetry = com.example.connectors.DeviceTelemetry(
                        batteryPct = 68, isCharging = true, tempC = 32.0,
                        storageFreeGb = 84.0, storageUsedGb = 44.0, storageTotalGb = 128.0,
                        ramFreeGb = 3.9, ramUsedGb = 4.1, ramTotalGb = 8.0,
                        networkLabel = "Wi-Fi",
                    ),
                    btGear = null,
                    nowPlaying = com.example.connectors.NowPlayingSnapshot(),
                    mediaEnabled = false,
                    eventDays = setOf(1, 12, 26),
                    compassHeadingDeg = 135f,
                    contactsPermission = false,
                )
                assertNotNull(
                    "buildViews failed for ${desc.id} ($palette, $shape)",
                    desc.buildViews(rc).apply(context, parent),
                )
            }
        }
    }

    @Test
    fun `single contact widget applies chosen organic shape to both card and avatar`() {
        val parent = FrameLayout(context)
        val settings = com.example.data.local.UserSettings(
            pinnedContactName = "Aarav Sharma",
            pinnedContactPhone = "+15551234567",
            pinnedContactInitials = "AS",
            widgetShapes = mapOf("single_contact" to "clover"),
        )
        val rc = com.example.widgets.WidgetRenderContext(
            context = context,
            settings = settings,
            bindings = emptyMap(),
            telemetry = null,
            btGear = null,
            nowPlaying = com.example.connectors.NowPlayingSnapshot(),
            mediaEnabled = false,
            eventDays = emptySet(),
            compassHeadingDeg = 0f,
            contactsPermission = true,
        )
        val root = com.example.widgets.WidgetRenderers.singleContact(rc).apply(context, parent)
        assertNotNull(root.findViewById(R.id.contact_bg))
        assertNotNull(root.findViewById(R.id.contact_avatar_bg))
        assertEquals("clover", rc.shapeFor("single_contact", "circle"))
        assertEquals(R.drawable.shape_bg_clover, shapeDrawableRes("clover", isWide = false))
    }

    @Test
    fun `compass math computes circular mean, shortest-angle smoothing, and display remapping`() {
        val northAvg = CompassTorchManager.circularMeanDegrees(listOf(355f, 5f))
        assertTrue("Expected ~0°, got $northAvg", northAvg < 1f || northAvg > 359f)

        val smoothed = CompassTorchManager.smoothAngleDegrees(current = 350f, target = 10f, alpha = 0.5f)
        assertTrue("Expected shortest arc across north (~0°), got $smoothed", smoothed < 1f || smoothed > 359f)

        val identity = FloatArray(9).apply { this[0] = 1f; this[4] = 1f; this[8] = 1f }
        val outR = FloatArray(9)
        val outOri = FloatArray(3)
        val rotations = listOf(
            android.view.Surface.ROTATION_0,
            android.view.Surface.ROTATION_90,
            android.view.Surface.ROTATION_180,
            android.view.Surface.ROTATION_270,
        )
        for (rot in rotations) {
            val az = CompassTorchManager.calculateAzimuthFromMatrix(identity, rot, outR, outOri)
            assertFalse("Azimuth must not be NaN for rotation=$rot", az.isNaN())
            assertTrue("Azimuth must be normalized [0, 360) for rotation=$rot, got $az", az in 0f..360f)
        }
    }

    @Test
    fun `WidgetArt renders non-empty bitmaps for compass dial and liquid bubbles across shapes`() {
        val palette = com.example.ui.shapes.PixelPalettes.resolve("pastel", context)
        for (shape in listOf("clover", "burst", "cookie", "teardrop", "pebble")) {
            val compass = com.example.widgets.WidgetArt.compassDialOverlay(context, palette, 215f, torchOn = true, shapeId = shape, drawCardBg = false)
            assertEquals(360, compass.width)
            assertEquals(360, compass.height)
            val bubble = com.example.widgets.WidgetArt.liquidBubbleOverlay(context, palette, "BATTERY", "88%", "Charging ⚡", 0.88f, shape, drawCardBg = false)
            assertEquals(360, bubble.width)
            assertEquals(360, bubble.height)
        }
    }

    @Test
    fun `one-time system color reset clears stale custom palette once and preserves later choices`() = kotlinx.coroutines.runBlocking {
        val prefs = com.example.data.local.AppPreferences(context)
        prefs.clearColorMigrationFlagForTest()
        prefs.setWidgetPalette("plum")
        prefs.setWidgetColor("pebble_weather", "obsidian")
        val firstRun = prefs.runOneTimeSystemColorReset()
        assertTrue("First run must perform reset", firstRun)
        assertEquals("system", prefs.current().widgetPalette)
        assertEquals("system", prefs.current().colorForWidget("pebble_weather"))

        // User picks a custom palette AFTER the one-time migration
        prefs.setWidgetColor("pebble_weather", "pastel")
        val secondRun = prefs.runOneTimeSystemColorReset()
        assertFalse("Second run must be a no-op", secondRun)
        assertEquals("pastel", prefs.current().colorForWidget("pebble_weather"))
    }

    @Test
    fun `media seek helpers clamp cleanly and estimate live playback position`() {
        val dur = 195_000L // 3:15
        assertEquals(0L, com.example.connectors.MediaAndAlertsListenerService.computeClampedSeekMs(5_000L, -15_000L, dur))
        assertEquals(75_000L, com.example.connectors.MediaAndAlertsListenerService.computeClampedSeekMs(60_000L, 15_000L, dur))
        assertEquals(dur, com.example.connectors.MediaAndAlertsListenerService.computeClampedSeekMs(190_000L, 15_000L, dur))
        assertEquals(97_500L, com.example.connectors.MediaAndAlertsListenerService.computeFractionSeekMs(0.5f, dur))
        assertEquals(0L, com.example.connectors.MediaAndAlertsListenerService.computeFractionSeekMs(-0.2f, dur))
        assertEquals(dur, com.example.connectors.MediaAndAlertsListenerService.computeFractionSeekMs(1.4f, dur))

        val snap = com.example.connectors.NowPlayingSnapshot(
            title = "Kaafi Hai Na",
            artist = "Test Artist",
            isPlaying = true,
            positionMs = 60_000L,
            durationMs = dur,
            playbackSpeed = 1f,
            lastUpdateRealtimeMs = 1_000L,
            hasSession = true,
            packageName = "com.spotify.music",
        )
        assertEquals(70_000L, snap.estimatedPositionMs(nowRealtimeMs = 11_000L))
        assertEquals("1:10", snap.positionLabel(nowRealtimeMs = 11_000L))
        assertEquals("3:15", snap.durationLabel())
        assertEquals("Music", snap.sourceLabel())

        // Paused track must NOT advance position
        val paused = snap.copy(isPlaying = false)
        assertEquals(60_000L, paused.estimatedPositionMs(nowRealtimeMs = 50_000L))
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun `analog clock 180-degree orbiting second hand renders both top dot and bottom date badge`() {
        val palette = com.example.ui.shapes.PixelPalettes.resolve("pastel", context)
        val bmp = com.example.widgets.createSecondHandWithDateBitmap(context, palette, "SAT 26", size = 360)
        assertEquals(360, bmp.width)
        assertEquals(360, bmp.height)

        var topPixels = 0
        var bottomPixels = 0
        for (y in 0..80) {
            for (x in 120..240) {
                if (android.graphics.Color.alpha(bmp.getPixel(x, y)) > 0) topPixels++
            }
        }
        for (y in 280..359) {
            for (x in 80..280) {
                if (android.graphics.Color.alpha(bmp.getPixel(x, y)) > 0) bottomPixels++
            }
        }
        assertTrue("Expected visible seconds dot at top (0°), got $topPixels px", topPixels > 50)
        assertTrue("Expected visible date badge at bottom (180°), got $bottomPixels px", bottomPixels > 200)
    }

    @Test
    fun `full-bleed media widget inflates with seek segments and jump buttons and new WidgetArt renders cleanly`() {
        val palette = com.example.ui.shapes.PixelPalettes.resolve("pastel", context)
        val fakeArt = android.graphics.Bitmap.createBitmap(200, 200, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(180, 60, 90))
        }
        assertEquals(440, com.example.widgets.WidgetArt.fullBleedMediaBackdrop(palette, fakeArt).width)
        assertEquals(440, com.example.widgets.WidgetArt.fullBleedMediaBackdrop(palette, null).width)
        assertEquals(560, com.example.widgets.WidgetArt.wavyMediaBar(0.65f, isPlaying = true).width)
        assertEquals(220, com.example.widgets.WidgetArt.batteryGaugeRing(context, palette, 78, true).width)
        assertEquals(220, com.example.widgets.WidgetArt.hydrationDropGauge(context, palette, 0.5f, 1000).width)
        assertEquals(260, com.example.widgets.WidgetArt.segmentedBatteryBar(palette, 64, false).width)

        val rc = com.example.widgets.WidgetRenderContext(
            context = context,
            settings = com.example.data.local.UserSettings(),
            bindings = emptyMap(),
            telemetry = null,
            btGear = null,
            nowPlaying = com.example.connectors.NowPlayingSnapshot(
                title = "Kaafi Hai Na",
                artist = "Priyansh Srivastava",
                isPlaying = true,
                positionMs = 60_000L,
                durationMs = 195_000L,
                hasSession = true,
                albumArt = fakeArt,
                packageName = "com.google.android.apps.youtube.music",
            ),
            mediaEnabled = true,
            eventDays = emptySet(),
            compassHeadingDeg = 0f,
            contactsPermission = false,
        )
        val view = com.example.widgets.WidgetRenderers.nowPlaying(rc).apply(context, FrameLayout(context))
        val waveFlipper = view.findViewById<android.widget.ViewFlipper>(R.id.np_wave_flipper)
        assertNotNull("Now Playing must contain animated wavy scrubber ViewFlipper", waveFlipper)
        assertEquals(6, waveFlipper.childCount)
        assertTrue(waveFlipper.isAutoStart)
        assertNotNull(view.findViewById(R.id.np_seek_25))
        assertNotNull(view.findViewById(R.id.np_seek_50))
        assertNotNull(view.findViewById(R.id.np_seek_75))
        assertNotNull(view.findViewById(R.id.np_seek_95))
        assertNotNull(view.findViewById(R.id.np_rewind))
        assertNotNull(view.findViewById(R.id.np_forward))
        assertNotNull(view.findViewById(R.id.np_toggle))
    }

    @Test
    fun `ScreenOnLiveSyncController starts and stops cleanly on screen transitions`() {
        com.example.widgets.ScreenOnLiveSyncController.stop(context)
        assertFalse(com.example.widgets.ScreenOnLiveSyncController.isRunning)

        com.example.widgets.ScreenOnLiveSyncController.start(context, tickMs = 60_000L)
        assertTrue(com.example.widgets.ScreenOnLiveSyncController.isRunning)

        com.example.widgets.ScreenOnLiveSyncController.stop(context)
        assertFalse(com.example.widgets.ScreenOnLiveSyncController.isRunning)
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun `battery and screen time bubbles animate via 6-frame ViewFlipper within Binder IPC budget`() {
        val palette = com.example.ui.shapes.PixelPalettes.resolve("pastel", context)
        val frames = com.example.widgets.WidgetArt.liquidWaveFrames(
            palette = palette,
            fillRatio = 0.62f,
            shapeId = "cookie",
            frameCount = 6,
            size = 120,
            isCharging = true,
            drawSurfaceHalo = false,
        )
        assertEquals(6, frames.size)
        var totalBytes = 0
        for (bmp in frames) {
            assertEquals(120, bmp.width)
            assertEquals(120, bmp.height)
            totalBytes += bmp.allocationByteCount
        }
        assertTrue("Expected wave frames under 500 KB IPC budget, got $totalBytes bytes", totalBytes < 500_000)

        fun countDiffPixels(a: android.graphics.Bitmap, b: android.graphics.Bitmap): Int {
            var diffs = 0
            for (y in 0 until a.height step 2) {
                for (x in 0 until a.width step 2) {
                    if (a.getPixel(x, y) != b.getPixel(x, y)) diffs++
                }
            }
            return diffs
        }
        val diff01 = countDiffPixels(frames[0], frames[1])
        val diff03 = countDiffPixels(frames[0], frames[3])
        assertTrue("Expected visible wave motion between frame 0 and 1, got $diff01 diff px", diff01 > 30)
        assertTrue("Expected visible wave motion between frame 0 and 3, got $diff03 diff px", diff03 > 60)

        val parent = FrameLayout(context)
        for (mode in listOf("system", "pastel", "obsidian")) {
            val rc = com.example.widgets.WidgetRenderContext(
                context = context,
                settings = com.example.data.local.UserSettings(
                    widgetPalette = mode,
                    widgetColors = mapOf("battery_bubble" to mode, "screen_bubble" to mode),
                ),
                bindings = emptyMap(),
                telemetry = com.example.connectors.DeviceTelemetry(
                    batteryPct = 74, isCharging = true, tempC = 31.0,
                    storageFreeGb = 80.0, storageUsedGb = 48.0, storageTotalGb = 128.0,
                    ramFreeGb = 4.0, ramUsedGb = 4.0, ramTotalGb = 8.0,
                    networkLabel = "Wi-Fi",
                ),
                btGear = null,
                nowPlaying = com.example.connectors.NowPlayingSnapshot(),
                mediaEnabled = false,
                eventDays = emptySet(),
                compassHeadingDeg = 0f,
                contactsPermission = false,
            )

            val battView = com.example.widgets.WidgetRenderers.batteryBubble(rc).apply(context, parent)
            val battFlipper = battView.findViewById<android.widget.ViewFlipper>(R.id.wave_flipper)
            assertNotNull("Battery bubble must contain ViewFlipper ($mode)", battFlipper)
            assertEquals(6, battFlipper.childCount)
            assertEquals(260, battFlipper.flipInterval)
            assertTrue("Battery bubble ViewFlipper must autoStart ($mode)", battFlipper.isAutoStart)
            assertEquals("74%", battView.findViewById<android.widget.TextView>(R.id.bubble_value).text.toString())

            val screenView = com.example.widgets.WidgetRenderers.screenBubble(rc).apply(context, parent)
            val screenFlipper = screenView.findViewById<android.widget.ViewFlipper>(R.id.wave_flipper)
            assertNotNull("Screen Time bubble must contain ViewFlipper ($mode)", screenFlipper)
            assertEquals(6, screenFlipper.childCount)
            assertEquals(260, screenFlipper.flipInterval)
            assertTrue("Screen Time bubble ViewFlipper must autoStart ($mode)", screenFlipper.isAutoStart)
            assertNull(
                "Liquid bubble text container must remain frameless/minimal (no opaque box)",
                battView.findViewById<android.view.View>(R.id.bubble_text_halo).background,
            )
        }
    }

    @Test
    fun `all registered widgets support lock-screen keyguard and mirrored animations stay under Binder IPC limit`() {
        val pm = context.packageManager
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName)
        val receivers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryBroadcastReceivers(intent, PackageManager.GET_META_DATA)
        }
        val androidNs = "http://schemas.android.com/apk/res/android"
        for (ri in receivers) {
            val parser = ri.activityInfo.loadXmlMetaData(pm, AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            assertNotNull(parser)
            parser.use { p ->
                var event = p.eventType
                var foundCategory = false
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && p.name == "appwidget-provider") {
                        val cat = p.getAttributeIntValue(androidNs, "widgetCategory", 0)
                        val hasHome = (cat and android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
                        val hasKeyguard = (cat and android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD) != 0
                        assertTrue("Provider ${ri.activityInfo.name} must support home_screen", hasHome)
                        assertTrue("Provider ${ri.activityInfo.name} must support keyguard lock screen", hasKeyguard)
                        foundCategory = true
                        break
                    }
                    event = p.next()
                }
                assertTrue("Missing widgetCategory on ${ri.activityInfo.name}", foundCategory)
            }
        }

        val palette = com.example.ui.shapes.PixelPalettes.resolve("pastel", context)
        val backdrop = com.example.widgets.WidgetArt.fullBleedMediaBackdrop(palette, null)
        val mediaWaveFrames = com.example.widgets.WidgetArt.wavyMediaBarFrames(0.55f, isPlaying = true)
        val mediaTotalBytes = backdrop.allocationByteCount + mediaWaveFrames.sumOf { it.allocationByteCount }
        assertTrue("Now Playing backdrop + 6 wave frames must stay under 600 KB, got $mediaTotalBytes", mediaTotalBytes < 600_000)

        val dropFrames = com.example.widgets.WidgetArt.hydrationDropFrames(context, palette, 0.5f, 1000)
        val dropTotalBytes = dropFrames.sumOf { it.allocationByteCount }
        assertEquals(6, dropFrames.size)
        assertTrue("Hydration drop 6 frames must stay under 300 KB, got $dropTotalBytes", dropTotalBytes < 300_000)

        val pulseFrames = com.example.widgets.WidgetArt.pulseDotFrames(palette)
        assertEquals(2, pulseFrames.size)
        assertTrue(pulseFrames.sumOf { it.allocationByteCount } < 5_000)

        val parent = FrameLayout(context)
        val rc = com.example.widgets.WidgetRenderContext(
            context = context,
            settings = com.example.data.local.UserSettings(),
            bindings = emptyMap(),
            telemetry = null,
            btGear = null,
            nowPlaying = com.example.connectors.NowPlayingSnapshot(),
            mediaEnabled = false,
            eventDays = emptySet(),
            compassHeadingDeg = 90f,
            contactsPermission = false,
        )
        val qlView = com.example.widgets.WidgetRenderers.quickLog(rc).apply(context, parent)
        val qlFlipper = qlView.findViewById<android.widget.ViewFlipper>(R.id.ql_drop_flipper)
        assertNotNull(qlFlipper)
        assertEquals(6, qlFlipper.childCount)
        assertTrue(qlFlipper.isAutoStart)

        val compassView = com.example.widgets.WidgetRenderers.compassTools(rc).apply(context, parent)
        val pulseFlipper = compassView.findViewById<android.widget.ViewFlipper>(R.id.compass_pulse_flipper)
        assertNotNull(pulseFlipper)
        assertEquals(2, pulseFlipper.childCount)
        assertTrue(pulseFlipper.isAutoStart)
    }
}
