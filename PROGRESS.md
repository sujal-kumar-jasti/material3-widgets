# Material 3 Widgets — Progress

## Completed MVP Scope (2026-12-24)
- **Brand & Project Setup**: Unique `applicationId` (`com.aistudio.materialwidgets.k8x2mp`), `app_name` = `Material 3 Widgets`, custom adaptive launcher icon, bundled Google Fonts (`Outfit`, `Plus Jakarta Sans`, `JetBrains Mono`), `minSdk = 26` for Health Connect 1.1.0.
- **Core Engines**:
  - `CapabilityRegistry` allowlist covering Device Stats, Manual Entry, Calendar, Usage Stats, Health Connect, Weather, and explicit `UNSUPPORTED` system limits.
  - `WidgetSpec` v1 schema, JSON serializer (with personal-data stripping for sharing), and strict `WidgetSpecValidator`.
  - `GoalEngine` with classification, honest feasibility badges (`FULL`, `ASSISTED`, `GUIDED`, `UNSUPPORTED`), approval workflow, WorkManager reminders, and offline rule fallback.
  - `AutomationEngine` evaluating `WHEN/IF/THEN` rules with 1-hour cooldown and notification output.
- **Local-First Persistence & Sync**:
  - Room database (`widgets`, `widget_versions`, `goals`, `manual_logs`, `automation_rules`, `connector_cache`, `activity_events`).
  - DataStore Preferences for appearance, simulated frost background URI, Weather city, privacy consents, and AI usage counter.
  - Periodic WorkManager sync (`WidgetSyncWorker`, 30-min interval) and one-time reminders (`ReminderWorker`).
- **Live Connectors**:
  - Device Stats (clock, battery, storage, network).
  - Manual Entry & Logs (water, focus, habits, daily spend, milestone countdown).
  - On-Device Calendar (`CalendarContract`, `READ_CALENDAR`).
  - Screen Time (`UsageStatsManager`, Usage Access Settings redirect).
  - Health Connect (`connect-client:1.1.0` for steps & sleep).
  - Weather (Open-Meteo keyless forecast + geocoding, cached locally).
- **Glance Home-Screen Widgets**:
  - Morning Dashboard, Compact Device Pulse, interactive Quick Log (`+250 ml` ActionCallback), and Today Agenda receivers with `requestPinAppWidget` support.
- **AI Layer**:
  - Firebase AI Logic with App Check (`configureAppCheck(this, intent)` in `MainActivity.onCreate()`).
  - `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with split-timeout failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
  - Streaming structured JSON output for both the Universal Request Router and 3-variation AI Widget Studio (plus multimodal screenshot input via Photo Picker).
- **UI Screens**: Home, Widgets Library (10 presets), Create (AI Widget Studio + block editor + Undo + JSON import/export), Activity (Goals/Automations/Logs), and Settings & Privacy.

## Pixel Expressive Redesign (2026-12-24)
- **8 Organic Home-Screen Glance Widgets** (`PixelGlanceWidgets.kt` + `OrganicWidgetBitmaps.kt`): Scalloped Analog Clock, Stacked Pill Digital Clock, Organic Pebble Weather, 4-Lobed Clover Quick-Capture Hub, Circular Focus Timer Dial, Dual World Clock, Dot-Matrix Streak & Battery, and People & Quick Messages (`ACTION_DIAL`/`ACTION_SENDTO`).
- **One-Tap Pinning & Drag Guide**: `WidgetPinHelper` maps all 8 organic shapes + 4 classic cards with a `WidgetPinnedReceiver` confirmation logger and a step-by-step Drag Guide bottom sheet when launchers block programmatic pinning.
- **5 Expressive Palettes**: Pixel Pastel, Soft Cream, Deep Plum, Mint Sage, and Obsidian — synced across the in-app wallpaper mockup, Home Bento grid, and live home-screen Glance widgets.
- **Contacts & Quick Message Connector**: Added Play-policy compliant `READ_CONTACTS` + `ContactsConnector` (no `READ_SMS` or `READ_CALL_LOG`).
- **Permissions Center**: Elevated Contacts, Calendar, Coarse Location, Notifications, Usage Access, and Health Connect inside Settings with honest policy notes, plus second world clock city selector.
- **AI Studio Shape Silhouettes**: Optional backwards-compatible `shape` property added to `WidgetAppearance` with selector chips in Create Studio.

## Dynamic Weather, 12 Shapes & System Wallpaper Colors (2026-12-24)
- **Live Weather & City Reverse-Geocoding** (`WeatherConnector.kt`, `Scheduler.kt`): Auto-refreshes coarse/network location via `LocationManager.getCurrentLocation`, resolves actual city/locality names via Android `Geocoder` with BigDataCloud keyless reverse-geocode fallback (eliminating raw `Current (lat, lon)` labels and auto-repairing legacy values), shows dynamic weather condition icons/labels, shortens `WidgetSyncWorker` interval to 15 minutes, and adds an in-widget `↻` refresh button (`RefreshWeatherAction`).
- **12 Customizable Organic Shapes Across All Widgets** (`OrganicShapePaths.kt`, `OrganicWidgetBitmaps.kt`, `PixelShapeWidgets.kt`, `WidgetsScreen.kt`, `HomeScreen.kt`, `CreateStudioScreen.kt`): Expanded to `scallop`, `pebble`, `clover`, `cookie`, `burst`, `arch`, `squircle`, `pill`, `circle`, `gem`, `slanted`, and `rounded` — selectable per widget or applied globally to all widgets in both app previews and home-screen Glance widgets.
- **System Wallpaper Material You Default** (`ExpressivePalettes.kt`, `AppPreferences.kt`, `GlanceWidgets.kt`, `PixelGlanceWidgets.kt`): Defaulted `widgetPalette` to `"system"` so the app, in-app previews, and all 12 home-screen Glance widgets (both organic Pixel shapes and classic data cards) adapt automatically to the device's Android 12+ wallpaper dynamic color scheme.

