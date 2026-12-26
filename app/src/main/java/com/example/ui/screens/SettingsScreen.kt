package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.connectors.GeocodingResult
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.data.local.UserSettings
import com.example.ui.components.PillTag
import com.example.ui.components.ShapeSelectorRow
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.shapes.PixelPalettes
import com.example.ui.theme.AppTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.widgets.LiveWidgetSystemReceiver

private val GLOBAL_TINTS = listOf("#174A52", "#214E3E", "#2B3A67", "#7A5117", "#53335B", "#263238")

private val WORLD_CITIES = listOf(
    "London" to "Europe/London",
    "Tokyo" to "Asia/Tokyo",
    "New York" to "America/New_York",
    "Mumbai" to "Asia/Kolkata",
    "Berlin" to "Europe/Berlin",
    "Sydney" to "Australia/Sydney",
)

@Composable
fun SettingsScreen(
    settings: UserSettings,
    connectorStatuses: List<ConnectorStatus>,
    cityResults: List<GeocodingResult>,
    citySearching: Boolean,
    exportedJson: String?,
    onBack: () -> Unit,
    onRefreshStatuses: () -> Unit,
    onUpdateAppearance: (Float?, Int?, String?, Boolean?, Boolean?) -> Unit,
    onResetAllColors: () -> Unit,
    onApplyShapeToAll: (String) -> Unit,
    onToggleAutoWeatherLoc: (Boolean) -> Unit,
    onSelectWorldCity: (String, String) -> Unit,
    onSetFrostUri: (String?) -> Unit,
    onSetAllowContextAi: (Boolean) -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectCity: (GeocodingResult) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onPrepareExport: () -> Unit,
    onClearExport: () -> Unit,
    onWipeAllData: () -> Unit,
    onToast: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val previewPalette = remember(context) { PixelPalettes.resolve("system", context) }

    var cityQuery by remember { mutableStateOf("") }
    var showWipeConfirm by remember { mutableStateOf(false) }

    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var isUnrestrictedBattery by remember {
        mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, powerManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUnrestrictedBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                onRefreshStatuses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) { onRefreshStatuses() }

    LaunchedEffect(exportedJson) {
        if (!exportedJson.isNullOrBlank()) {
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "Material 3 Widgets backup")
                putExtra(Intent.EXTRA_TEXT, exportedJson)
            }
            context.startActivity(Intent.createChooser(share, "Export local JSON backup"))
            onClearExport()
        }
    }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            onRefreshStatuses()
            onToast(if (granted) "Contacts access granted — People widget ready" else "Contacts denied")
        },
    )

    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) LiveWidgetSystemReceiver.registerCalendarObserverIfPermitted(context)
            onRefreshStatuses()
            onToast(if (granted) "Calendar access granted" else "Calendar denied")
        },
    )

    val locationMultiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { result ->
            val anyGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (anyGranted) onUseDeviceLocation()
            else onToast("Location denied — search a city manually below")
            onRefreshStatuses()
        },
    )

    val bluetoothPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            onRefreshStatuses()
            onToast(if (granted) "Bluetooth Connect granted — Gear battery ready" else "Bluetooth Connect denied")
        },
    )

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            onToast(if (granted) "Notifications enabled for reminders & alerts" else "Notifications off")
        },
    )

    val healthPerms = remember {
        setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
        )
    }

    val healthPermLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
        onResult = { granted ->
            onRefreshStatuses()
            onToast(
                if (granted.containsAll(healthPerms)) "Health Connect access granted"
                else "Health Connect access skipped or incomplete"
            )
        },
    )

    val frostPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        it,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                onSetFrostUri(it.toString())
            }
        },
    )

    val statusById = remember(connectorStatuses) { connectorStatuses.associateBy { it.id } }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Settings & Permissions", style = MaterialTheme.typography.headlineLarge.copy(fontFamily = OutfitFontFamily), color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Permissions center, shapes, per-widget color resets, weather location, and privacy controls.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Open Permissions Center (no Card!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Permissions Center", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily), color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Grant only the live connectors you want. Everything stays strictly local on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    PermissionOpenRow(
                        icon = Icons.Outlined.GraphicEq,
                        title = "Notification Access (Now Playing)",
                        subtitle = "Live media controls & unread counts — never reads message text",
                        isReady = statusById["media"]?.availability == DataAvailability.READY,
                        buttonLabel = "Open",
                        testTag = "perm_notif_listener_button",
                        onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                .onFailure { onToast("Open Android Settings → Notification access") }
                        },
                    )
                    PermissionOpenRow(
                        icon = Icons.Outlined.Bluetooth,
                        title = "Bluetooth Gear Battery",
                        subtitle = "Shows connected earbuds, headphones & watch charge",
                        isReady = statusById["bluetooth"]?.availability == DataAvailability.READY,
                        buttonLabel = "Allow",
                        testTag = "perm_bluetooth_button",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                bluetoothPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            } else {
                                onRefreshStatuses()
                            }
                        },
                    )
                    PermissionOpenRow(
                        icon = Icons.Outlined.LocationOn,
                        title = "Precise Location (Weather)",
                        subtitle = "Foreground-only GPS for accurate local weather & city name",
                        isReady = statusById["weather"]?.availability == DataAvailability.READY && settings.autoWeatherLocation,
                        buttonLabel = "Allow",
                        testTag = "perm_location_button",
                        onClick = {
                            locationMultiLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                )
                            )
                        },
                    )
                    PermissionOpenRow(
                        icon = Icons.Outlined.Contacts,
                        title = "Contacts (People & Messages)",
                        subtitle = "Starred contacts with instant Call & SMS composer buttons",
                        isReady = statusById["contacts"]?.availability == DataAvailability.READY,
                        buttonLabel = "Allow",
                        testTag = "perm_contacts_button",
                        onClick = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) },
                    )
                    PermissionOpenRow(
                        icon = Icons.Outlined.CalendarToday,
                        title = "Calendar Agenda",
                        subtitle = "Next Event countdown & daily agenda",
                        isReady = statusById["calendar"]?.availability == DataAvailability.READY,
                        buttonLabel = "Allow",
                        testTag = "perm_calendar_button",
                        onClick = { calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR) },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionOpenRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Notifications",
                            subtitle = "Reminders, focus timer alerts, and battery rules",
                            isReady = false,
                            buttonLabel = "Allow",
                            testTag = "perm_notif_button",
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        )
                    }
                    PermissionOpenRow(
                        icon = Icons.Outlined.BarChart,
                        title = "Usage Access (Screen Time)",
                        subtitle = "Opens Android Settings — enables Screen Time liquid bubble",
                        isReady = statusById["usage"]?.availability == DataAvailability.READY,
                        buttonLabel = "Open",
                        testTag = "perm_usage_button",
                        onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    )
                    PermissionOpenRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = "Health Connect",
                        subtitle = "Steps orbital ring & sleep summary via Health Connect",
                        isReady = statusById["health"]?.availability == DataAvailability.READY,
                        buttonLabel = "Connect",
                        testTag = "perm_health_button",
                        onClick = {
                            runCatching { healthPermLauncher.launch(healthPerms) }
                                .onFailure { onToast("Install or update Health Connect from Play Store first") }
                        },
                    )
                    PermissionOpenRow(
                        icon = Icons.Outlined.BatteryChargingFull,
                        title = "Unrestricted Battery (Live Widgets)",
                        subtitle = if (isUnrestrictedBattery) {
                            "Unrestricted — background sync & event receivers stay active"
                        } else {
                            "Recommended: set this app to Unrestricted so Android doesn't pause widgets"
                        },
                        isReady = isUnrestrictedBattery,
                        buttonLabel = "Guide",
                        testTag = "perm_battery_guide_button",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.onFailure {
                                onToast("Open Android Settings → Apps → Material 3 Widgets → Battery → Unrestricted")
                            }
                        },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Play Policy Note: We never request READ_SMS, READ_CALL_LOG, ACCESS_BACKGROUND_LOCATION, or CAMERA. Torch uses CameraManager.setTorchMode and People uses safe Call/SMS intents.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }

            // Per-widget colors, Shape & World Clock
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Widget Colors & Shape", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily), color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        text = "Every widget starts in your System Wallpaper color. Tap the spark icon on any widget to customize its own color independently.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onResetAllColors,
                        modifier = Modifier.testTag("reset_all_widget_colors_button"),
                    ) {
                        Text("Reset all widget colors to Wallpaper (${settings.widgetColors.size} custom)")
                    }

                    Text("Apply Shape to All 15 Widgets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ShapeSelectorRow(
                        selectedShapeId = settings.shapeForWidget("pebble_weather"),
                        palette = previewPalette,
                        onSelectShape = onApplyShapeToAll,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Second World Clock City", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WORLD_CITIES, key = { it.first }) { (city, zoneId) ->
                            FilterChip(
                                selected = settings.worldCityName.equals(city, ignoreCase = true),
                                onClick = { onSelectWorldCity(city, zoneId) },
                                label = { Text(city) },
                                shape = RoundedCornerShape(50),
                            )
                        }
                    }
                }
            }

            item { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }

            // Widget surface defaults
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Widget Defaults & Privacy Mask", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily), color = MaterialTheme.colorScheme.onBackground)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hide private values globally", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                        Switch(checked = settings.privacyMaskAll, onCheckedChange = { onUpdateAppearance(null, null, null, null, it) })
                    }
                    Column {
                        Text("Classic widget opacity: ${(settings.globalOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = settings.globalOpacity, onValueChange = { onUpdateAppearance(it, null, null, null, null) }, valueRange = 0.75f..1.0f)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { frostPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.testTag("pick_frost_image_button"),
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (settings.frostImageUri == null) "Frost photo" else "Change frost")
                        }
                        if (settings.frostImageUri != null) {
                            TextButton(onClick = { onSetFrostUri(null) }) { Text("Clear") }
                        }
                    }
                }
            }

            item { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }

            // Weather city & GPS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Weather Location (Open-Meteo)", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily), color = MaterialTheme.colorScheme.onBackground)
                    Text("Active city: ${settings.weatherCityName} · ${settings.weatherConditionLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-update city from location", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text("Resolves real city name on every refresh (never shows lat/long).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.autoWeatherLocation, onCheckedChange = onToggleAutoWeatherLoc)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cityQuery,
                            onValueChange = { cityQuery = it },
                            label = { Text("Search city") },
                            singleLine = true,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onSearchCity(cityQuery) }, modifier = Modifier.testTag("search_city_button")) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search weather city", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    if (citySearching) Text("Searching Open-Meteo…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    cityResults.forEach { res ->
                        Text(
                            text = listOfNotNull(res.name, res.admin1, res.country).joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectCity(res)
                                    cityQuery = ""
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    OutlinedButton(
                        onClick = {
                            locationMultiLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                )
                            )
                        },
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Use device location")
                    }
                }
            }

            item { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }

            // Diagnostics
            item {
                Text("Connector Diagnostics", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily), color = MaterialTheme.colorScheme.onBackground)
            }
            items(connectorStatuses, key = { it.id }) { status ->
                val isReady = status.availability == DataAvailability.READY
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (isReady) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (isReady) AppTheme.semantics.full else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(status.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        }
                        PillTag(text = status.availability.name.replace('_', ' '))
                    }
                    Text(status.statusDetail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Leaves phone: ${status.whatLeavesDevice}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Privacy & Data Export
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Privacy & Local Data", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily), color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share metric summary with AI", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text("Off by default. Only prompt text is sent unless enabled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.allowContextToAi, onCheckedChange = onSetAllowContextAi)
                    }
                    Text("AI requests made on this device: ${settings.aiRequestsCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPrepareExport, modifier = Modifier.weight(1f).testTag("export_data_button")) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        Button(
                            onClick = { showWipeConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).testTag("wipe_data_button"),
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset All")
                        }
                    }
                }
            }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Reset all local data?") },
            text = { Text("This deletes all saved widgets, goals, logs, rules, and preferences on this device. Starter defaults will be restored.") },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        onWipeAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Reset Everything") }
            },
            dismissButton = { TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PermissionOpenRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isReady: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isReady) AppTheme.semantics.full else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isReady) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = "Granted", tint = AppTheme.semantics.full, modifier = Modifier.size(22.dp))
            } else {
                FilledTonalButton(onClick = onClick, modifier = Modifier.testTag(testTag)) {
                    Text(buttonLabel)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    }
}
