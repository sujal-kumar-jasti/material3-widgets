# Known Android & Platform Limits

- **Home-Screen Widget Blur**: Android provides no universal live backdrop blur API for widgets. Widgets default to readable translucency (opacity, tint, corner radius), and inside the app an optional simulated frost photo selected via Photo Picker can be applied.
- **Background Refresh Timing**: Android WorkManager enforces a 15-minute minimum periodic interval; this app syncs every 15 minutes (with a manual `↻` refresh trigger on the Weather widget) and shows exact last-updated timestamps rather than claiming live real-time streaming.
- **Screen Time Variance**: `UsageStatsManager` aggregates foreground app events differently from Google's Digital Wellbeing, so totals may differ slightly.
- **Restricted System Actions**: Direct silent toggling of Wi-Fi/Bluetooth, reading SMS or call logs, banking/money transfers, and Accessibility-based scraping are intentionally excluded and reported as `UNSUPPORTED` with honest alternatives.
- **Health Connect Availability**: On devices without Health Connect installed or updated, the Health connector gracefully shows `Unavailable` or `Update Health Connect` without crashing.
- **Organic Widget Shapes on Home Screen**: Android Glance renders via `RemoteViews`, which cannot clip arbitrary Compose `Shape` paths; organic silhouettes (scalloped clock, pebble, clover, dot-matrix, focus dial) are rendered to crisp 360×360px bitmaps to stay well under RemoteViews memory limits.
- **Messages & Call History**: Reading SMS (`READ_SMS`) or call logs (`READ_CALL_LOG`) is restricted by Google Play to default Phone/SMS apps; the People & Messages widget uses `READ_CONTACTS` with safe one-tap `ACTION_DIAL` and `ACTION_SENDTO` composer intents instead.
