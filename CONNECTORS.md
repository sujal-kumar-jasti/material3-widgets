# Connectors

All connectors implement `com.example.connectors.Connector` (`id`, `name`, `supportedBindings`, `checkAvailability()`, `readAll()`, `act()`).

| Connector ID | Data Source | Permissions | Data Leaving Device |
| :--- | :--- | :--- | :--- |
| `device` | Clock, BatteryManager, StatFs, ConnectivityManager | None | None |
| `manual` | Room `manual_logs` (water, focus, habits, spend, countdown) | None | None |
| `calendar` | Android `CalendarContract.Instances` | `READ_CALENDAR` (optional runtime) | None (unless user enables AI context sharing) |
| `contacts` | Android `ContactsContract.CommonDataKinds.Phone` + `ACTION_DIAL` / `ACTION_SENDTO` | `READ_CONTACTS` (optional runtime; NO `READ_SMS` / `READ_CALL_LOG`) | None |
| `usage` | `UsageStatsManager` daily foreground stats | Usage Access (System Settings) | None |
| `health` | Health Connect SDK 1.1.0 (`StepsRecord`, `SleepSessionRecord`) | `READ_STEPS`, `READ_SLEEP` | None |
| `weather` | Open-Meteo forecast & geocoding REST API + Android `Geocoder` / BigDataCloud reverse-geocode | Optional `ACCESS_COARSE_LOCATION` | Selected city or coarse coordinates sent to `open-meteo.com` (and `api.bigdatacloud.net` only if on-device `Geocoder` is unavailable) |

## Adding a New Connector
1. Add its capability entries to `CapabilityRegistry.kt`.
2. Implement `Connector` under `com.example.connectors`.
3. Register it inside `AppContainer.kt` and `ConnectorHub.kt`.
4. Add any required runtime permission launcher card inside `SettingsScreen.kt`.
