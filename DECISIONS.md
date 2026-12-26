# Architectural Decisions

1. **Local-First Room Storage (No Login)** — All widgets, version history, goals, logs, rules, and caches live on-device in Room + DataStore. No sign-in wall is required.
2. **Firebase AI Logic with App Check** — Zero client-side API keys. Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`, 25s timeout) failing over only on transient errors to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`, 35s timeout).
3. **Structured `WidgetSpec` Only** — Gemini returns strict schema-validated JSON (`Schema.obj(...)`), never executable code. Unknown fields, invalid bindings, and malformed colors are rejected before rendering.
4. **Keyless Weather (Open-Meteo)** — Uses Retrofit + Moshi against Open-Meteo's free forecast and geocoding endpoints so live weather works out of the box with no billing setup.
5. **`minSdk = 26`** — Raised from 24 so official `androidx.health.connect:connect-client:1.1.0` integrates cleanly without alpha workarounds.
6. **Manual DI (`AppContainer`)** — Avoids annotation-processing overhead while preserving clean module separation between connectors, engines, repositories, and ViewModels.
7. **Zero-Permission Photo Picker** — Uses `ActivityResultContracts.PickVisualMedia` for both simulated frost backgrounds and AI Widget Studio screenshot references; no broad storage permissions requested.
