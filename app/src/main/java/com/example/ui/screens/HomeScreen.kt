package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.connectors.NowPlayingSnapshot
import com.example.connectors.QuickContact
import com.example.core.capability.CapabilityRegistry
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.core.model.GoalStatus
import com.example.core.model.RouterPlanResult
import com.example.core.model.SpecValidationResult
import com.example.core.model.WidgetSpecValidator
import com.example.data.local.GoalEntity
import com.example.data.local.UserSettings
import com.example.data.local.WidgetEntity
import com.example.ui.components.CalendarCountdownPreview
import com.example.ui.components.CapabilityBadge
import com.example.ui.components.CloverCapturePreview
import com.example.ui.components.CompassToolsPreview
import com.example.ui.components.DailyQuotePreview
import com.example.ui.components.DotMatrixPreview
import com.example.ui.components.FloatingWidgetSpecPreview
import com.example.ui.components.FocusTimerPreview
import com.example.ui.components.LiquidBubblePreview
import com.example.ui.components.NowPlayingPreview
import com.example.ui.components.PaletteSelectorRow
import com.example.ui.components.PebbleWeatherPreview
import com.example.ui.components.PeopleContactsPreview
import com.example.ui.components.PillTag
import com.example.ui.components.PixelWidgetPreview
import com.example.ui.components.ScallopedAnalogClockPreview
import com.example.ui.components.ShapeSelectorRow
import com.example.ui.components.StepsRingPreview
import com.example.ui.components.WorldClockPreview
import com.example.ui.shapes.PixelPalettes
import com.example.ui.theme.OutfitFontFamily
import com.example.viewmodel.RouterUiState
import com.example.widgets.WidgetPinHelper
import java.util.Calendar

private val PROMPT_SUGGESTIONS = listOf(
    "Morning widget with weather & steps",
    "Alert me when battery drops below 20%",
    "Remind me to stretch in 30 minutes",
    "Log 250 ml water",
    "7-day focus habit plan",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    widgets: List<WidgetEntity>,
    goals: List<GoalEntity>,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    connectorStatuses: List<ConnectorStatus>,
    contacts: List<QuickContact>,
    nowPlaying: NowPlayingSnapshot,
    isRefreshing: Boolean,
    routerState: RouterUiState,
    onSubmitPrompt: (String, Boolean) -> Unit,
    onDismissRouter: () -> Unit,
    onApprovePlan: (RouterPlanResult) -> Unit,
    onOpenStudioWithPrompt: (String) -> Unit,
    onEditWidget: (WidgetEntity) -> Unit,
    onDeleteWidget: (WidgetEntity) -> Unit,
    onQuickLog: (String, Double?, String?) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onMediaAction: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onShuffleQuote: () -> Unit,
    onSelectShape: (String, String) -> Unit,
    onSelectWidgetColor: (String, String) -> Unit,
    onApplyShapeToAll: (String) -> Unit,
    onOpenWeather: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshAll: () -> Unit,
    onDismissOnboarding: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val defaultWidgetPalette = remember(context) { PixelPalettes.resolve("system", context) }
    var commandText by rememberSaveable { mutableStateOf("") }
    var showLogDialog by remember { mutableStateOf(false) }
    var shapeDialogTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val nextEvent = bindings["calendar.today"]?.listItems?.firstOrNull()
    val outdoorTemp = bindings["weather.temperature"]?.displayValue ?: "—"
    val missingPerms = remember(connectorStatuses) {
        connectorStatuses.count {
            it.availability == DataAvailability.NEEDS_PERMISSION || it.availability == DataAvailability.NEEDS_SETUP
        }
    }

    val pinnedWidgets = remember(widgets) { widgets.filter { it.isPinnedOnHome } }
    val activeGoals = remember(goals) {
        goals.filter { it.status != GoalStatus.DONE.name && it.status != GoalStatus.CANCELLED.name }.take(3)
    }

    fun pinShape(glanceKind: String, title: String) {
        val ok = WidgetPinHelper.requestPin(context, glanceKind, title)
        onToast(
            if (ok) "Confirm '$title' in your launcher's Add prompt"
            else "Open Widgets tab for the step-by-step home screen drag guide"
        )
    }

    val screenMins = (bindings["usage.screen_time_today"]?.numericValue ?: 0.0).toInt()
    val screenLabel = if (screenMins > 0) "${screenMins / 60}h ${screenMins % 60}m" else "0m"
    val battPct = (bindings["device.battery"]?.numericValue ?: 84.0).toInt()
    val gearSub = bindings["bluetooth.devices"]?.secondaryText
        ?.takeIf { it.isNotBlank() && it != "Allow Bluetooth Connect" } ?: "Phone charge"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Minimal At-A-Glance Header floating on wallpaper
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${if (settings.hasRawCoordsCityName) "Updating…" else settings.weatherCityName.substringBefore(',')} · $outdoorTemp · ${settings.weatherConditionLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { onOpenWeather() }
                                    .testTag("home_weather_subtitle"),
                            )
                        }
                        IconButton(
                            onClick = onRefreshAll,
                            modifier = Modifier.testTag("home_refresh_button"),
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh all widgets", tint = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }

                    if (!nextEvent.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(
                                text = nextEvent,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Solid Material You AI Command Pill (no card frame)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.home_prompt_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            if (commandText.isNotBlank()) {
                                IconButton(
                                    onClick = { onSubmitPrompt(commandText, false) },
                                    modifier = Modifier.testTag("home_prompt_submit_button"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                            contentDescription = "Submit request",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(30.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = { if (commandText.isNotBlank()) onSubmitPrompt(commandText, false) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_prompt_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PROMPT_SUGGESTIONS) { suggestion ->
                            AssistChip(
                                onClick = {
                                    commandText = suggestion
                                    onSubmitPrompt(suggestion, false)
                                },
                                label = { Text(suggestion, maxLines = 1) },
                                shape = RoundedCornerShape(50),
                            )
                        }
                    }
                }
            }

            // Slim solid permissions pill
            if (missingPerms > 0) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable { onOpenSettings() }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("home_permissions_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Unlock $missingPerms live widget permissions",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Setup",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(visible = !settings.onboardingDismissed) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "15 organic widgets in wallpaper color — tap any widget's spark icon to customize shape & color",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissOnboarding,
                            modifier = Modifier.testTag("dismiss_onboarding_button"),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss tip", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Section header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live Canvas",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = onOpenWidgets,
                        modifier = Modifier.testTag("home_open_picker_button"),
                    ) {
                        Text("All 15 widgets")
                    }
                }
            }

            // Row 1: Analog Clock + Live Weather (each resolves its own palette!)
            item {
                val analogPal = remember(settings.colorForWidget("scallop_clock"), context) { PixelPalettes.resolve(settings.colorForWidget("scallop_clock"), context) }
                val weatherPal = remember(settings.colorForWidget("pebble_weather"), context) { PixelPalettes.resolve(settings.colorForWidget("pebble_weather"), context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FloatingWidgetSlot(
                        label = "Analog",
                        onShape = { shapeDialogTarget = "scallop_clock" to "Analog Clock" },
                        onPin = { pinShape("scallop_clock", "Analog Clock") },
                        modifier = Modifier.weight(1f),
                    ) {
                        ScallopedAnalogClockPreview(
                            palette = analogPal,
                            shapeId = settings.shapeForWidget("scallop_clock"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    FloatingWidgetSlot(
                        label = "Weather",
                        onShape = { shapeDialogTarget = "pebble_weather" to "Live Weather" },
                        onPin = { pinShape("pebble_weather", "Live Weather") },
                        modifier = Modifier.weight(1f),
                    ) {
                        PebbleWeatherPreview(
                            palette = weatherPal,
                            bindings = bindings,
                            settings = settings,
                            shapeId = settings.shapeForWidget("pebble_weather"),
                            onRefreshWeather = onOpenWeather,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_weather_widget"),
                        )
                    }
                }
            }

            // Row 2: Now Playing
            item {
                val mediaPal = remember(settings.colorForWidget("now_playing"), context) { PixelPalettes.resolve(settings.colorForWidget("now_playing"), context) }
                FloatingWidgetSlot(
                    label = "Now Playing",
                    onShape = { shapeDialogTarget = "now_playing" to "Now Playing" },
                    onPin = { pinShape("now_playing", "Now Playing") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    NowPlayingPreview(
                        palette = mediaPal,
                        nowPlaying = nowPlaying,
                        shapeId = settings.shapeForWidget("now_playing"),
                        onMediaAction = onMediaAction,
                    )
                }
            }

            // Row 3: Steps Orbital Ring + Next Event Arch
            item {
                val stepsPal = remember(settings.colorForWidget("steps_ring"), context) { PixelPalettes.resolve(settings.colorForWidget("steps_ring"), context) }
                val calPal = remember(settings.colorForWidget("calendar_countdown"), context) { PixelPalettes.resolve(settings.colorForWidget("calendar_countdown"), context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FloatingWidgetSlot(
                        label = "Steps",
                        onShape = { shapeDialogTarget = "steps_ring" to "Steps Orbital Ring" },
                        onPin = { pinShape("steps_ring", "Steps Orbital Ring") },
                        modifier = Modifier.weight(1f),
                    ) {
                        StepsRingPreview(
                            palette = stepsPal,
                            bindings = bindings,
                            settings = settings,
                            shapeId = settings.shapeForWidget("steps_ring"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    FloatingWidgetSlot(
                        label = "Next Event",
                        onShape = { shapeDialogTarget = "calendar_countdown" to "Next Event" },
                        onPin = { pinShape("calendar_countdown", "Next Event") },
                        modifier = Modifier.weight(1f),
                    ) {
                        CalendarCountdownPreview(
                            palette = calPal,
                            bindings = bindings,
                            shapeId = settings.shapeForWidget("calendar_countdown"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Row 4: Screen Time + Battery Liquid Bubbles
            item {
                val screenPal = remember(settings.colorForWidget("screen_bubble"), context) { PixelPalettes.resolve(settings.colorForWidget("screen_bubble"), context) }
                val battPal = remember(settings.colorForWidget("battery_bubble"), context) { PixelPalettes.resolve(settings.colorForWidget("battery_bubble"), context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FloatingWidgetSlot(
                        label = "Screen",
                        onShape = { shapeDialogTarget = "screen_bubble" to "Screen Time Bubble" },
                        onPin = { pinShape("screen_bubble", "Screen Time Bubble") },
                        modifier = Modifier.weight(1f),
                    ) {
                        LiquidBubblePreview(
                            palette = screenPal,
                            label = "Screen",
                            valueText = screenLabel,
                            subText = "Today's focus",
                            fillFraction = (screenMins / 240f).coerceIn(0.10f, 0.94f),
                            liquidColor = screenPal.accentSecondary,
                            shapeId = settings.shapeForWidget("screen_bubble"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    FloatingWidgetSlot(
                        label = "Battery",
                        onShape = { shapeDialogTarget = "battery_bubble" to "Battery & Gear" },
                        onPin = { pinShape("battery_bubble", "Battery & Gear") },
                        modifier = Modifier.weight(1f),
                    ) {
                        LiquidBubblePreview(
                            palette = battPal,
                            label = "Battery",
                            valueText = "$battPct%",
                            subText = gearSub,
                            fillFraction = (battPct / 100f).coerceIn(0.10f, 0.95f),
                            liquidColor = battPal.accent,
                            shapeId = settings.shapeForWidget("battery_bubble"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Row 5: Quick Hub Clover + Dot-Matrix Streak
            item {
                val cloverPal = remember(settings.colorForWidget("clover_capture"), context) { PixelPalettes.resolve(settings.colorForWidget("clover_capture"), context) }
                val dotPal = remember(settings.colorForWidget("dot_matrix"), context) { PixelPalettes.resolve(settings.colorForWidget("dot_matrix"), context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FloatingWidgetSlot(
                        label = "Quick Hub",
                        onShape = { shapeDialogTarget = "clover_capture" to "Quick Hub" },
                        onPin = { pinShape("clover_capture", "Quick Hub") },
                        modifier = Modifier.weight(1f),
                    ) {
                        CloverCapturePreview(
                            palette = cloverPal,
                            shapeId = settings.shapeForWidget("clover_capture"),
                            modifier = Modifier.fillMaxWidth(),
                            onQuickLog = { bind, amt, lbl -> onQuickLog(bind, amt, lbl) },
                        )
                    }
                    FloatingWidgetSlot(
                        label = "Streak",
                        onShape = { shapeDialogTarget = "dot_matrix" to "Dot-Matrix Streak" },
                        onPin = { pinShape("dot_matrix", "Dot-Matrix Streak") },
                        modifier = Modifier.weight(1f),
                    ) {
                        DotMatrixPreview(
                            palette = dotPal,
                            bindings = bindings,
                            settings = settings,
                            shapeId = settings.shapeForWidget("dot_matrix"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Row 6: Compass & Torch + Focus Timer Dial
            item {
                val compassPal = remember(settings.colorForWidget("compass_tools"), context) { PixelPalettes.resolve(settings.colorForWidget("compass_tools"), context) }
                val focusPal = remember(settings.colorForWidget("focus_timer"), context) { PixelPalettes.resolve(settings.colorForWidget("focus_timer"), context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FloatingWidgetSlot(
                        label = "Compass",
                        onShape = { shapeDialogTarget = "compass_tools" to "Compass & Torch" },
                        onPin = { pinShape("compass_tools", "Compass & Torch") },
                        modifier = Modifier.weight(1f),
                    ) {
                        CompassToolsPreview(
                            palette = compassPal,
                            settings = settings,
                            shapeId = settings.shapeForWidget("compass_tools"),
                            onToggleTorch = onToggleTorch,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    FloatingWidgetSlot(
                        label = "Focus Dial",
                        onShape = { shapeDialogTarget = "focus_timer" to "Focus Timer" },
                        onPin = { pinShape("focus_timer", "Focus Timer") },
                        modifier = Modifier.weight(1f),
                    ) {
                        FocusTimerPreview(
                            palette = focusPal,
                            settings = settings,
                            shapeId = settings.shapeForWidget("focus_timer"),
                            onToggleTimer = onToggleTimer,
                            onResetTimer = onResetTimer,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Row 7: Daily Quote
            item {
                val quotePal = remember(settings.colorForWidget("daily_quote"), context) { PixelPalettes.resolve(settings.colorForWidget("daily_quote"), context) }
                FloatingWidgetSlot(
                    label = "Daily Quote",
                    onShape = { shapeDialogTarget = "daily_quote" to "Daily Quote" },
                    onPin = { pinShape("daily_quote", "Daily Quote") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DailyQuotePreview(
                        palette = quotePal,
                        settings = settings,
                        shapeId = settings.shapeForWidget("daily_quote"),
                        onShuffleQuote = onShuffleQuote,
                    )
                }
            }

            // Row 8: World Clock
            item {
                val worldPal = remember(settings.colorForWidget("world_clock"), context) { PixelPalettes.resolve(settings.colorForWidget("world_clock"), context) }
                FloatingWidgetSlot(
                    label = "World Clock",
                    onShape = { shapeDialogTarget = "world_clock" to "World Clock" },
                    onPin = { pinShape("world_clock", "World Clock") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    WorldClockPreview(
                        palette = worldPal,
                        settings = settings,
                        shapeId = settings.shapeForWidget("world_clock"),
                    )
                }
            }

            // Row 9: People & Messages
            item {
                val peoplePal = remember(settings.colorForWidget("people_contacts"), context) { PixelPalettes.resolve(settings.colorForWidget("people_contacts"), context) }
                FloatingWidgetSlot(
                    label = "People & Messages",
                    onShape = { shapeDialogTarget = "people_contacts" to "People & Messages" },
                    onPin = { pinShape("people_contacts", "People & Messages") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PeopleContactsPreview(
                        palette = peoplePal,
                        contacts = contacts,
                        shapeId = settings.shapeForWidget("people_contacts"),
                        onCallContact = { p ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(p.phone)}")))
                            }
                        },
                        onSmsContact = { p ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(p.phone)}")))
                            }
                        },
                    )
                }
            }

            // Active goals as solid Material You containers
            if (activeGoals.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Active Goals",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        TextButton(onClick = onOpenActivity) { Text("View all") }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeGoals, key = { it.id }) { goal ->
                            Column(
                                modifier = Modifier
                                    .width(236.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable { onOpenActivity() }
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PillTag(text = goal.requestType)
                                    Text(goal.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(goal.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "Next: ${goal.nextStep}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Custom AI-Crafted Organic Widgets
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your Organic Widgets",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = { showLogDialog = true },
                        modifier = Modifier.testTag("home_quick_log_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log entry")
                    }
                }
            }

            if (pinnedWidgets.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(pinnedWidgets, key = { it.id }) { entity ->
                            val parsed = remember(entity.specJson) {
                                WidgetSpecValidator.parseAndValidate(
                                    entity.specJson,
                                    CapabilityRegistry.allowedWidgetBindings,
                                    rejectUnknownFields = false,
                                )
                            }
                            if (parsed is SpecValidationResult.Valid) {
                                Column(
                                    modifier = Modifier.width(176.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    FloatingWidgetSpecPreview(
                                        spec = parsed.spec,
                                        bindings = bindings,
                                        palette = defaultWidgetPalette,
                                        modifier = Modifier.testTag("home_widget_${entity.id}"),
                                        onClick = { onEditWidget(entity) },
                                    )
                                    Row(horizontalArrangement = Arrangement.Center) {
                                        IconButton(
                                            onClick = { pinShape(entity.glanceKind, entity.title) },
                                            modifier = Modifier.testTag("pin_widget_${entity.id}"),
                                        ) {
                                            Icon(Icons.Outlined.PushPin, contentDescription = "Pin widget", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(
                                            onClick = { onEditWidget(entity) },
                                            modifier = Modifier.testTag("edit_widget_${entity.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit widget", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteWidget(entity) },
                                            modifier = Modifier.testTag("delete_widget_${entity.id}"),
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete widget", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Router Plan Bottom Sheet
    if (routerState !is RouterUiState.Idle) {
        ModalBottomSheet(onDismissRequest = onDismissRouter) {
            when (routerState) {
                is RouterUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(routerState.progress, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is RouterUiState.PlanReady -> {
                    PlanReviewSheet(
                        plan = routerState.plan,
                        errorBanner = null,
                        onApprove = { onApprovePlan(routerState.plan) },
                        onOpenStudio = {
                            onDismissRouter()
                            onOpenStudioWithPrompt(routerState.plan.suggestedWidgetPrompt ?: routerState.plan.originalPrompt)
                        },
                        onCancel = onDismissRouter,
                    )
                }
                is RouterUiState.Error -> {
                    PlanReviewSheet(
                        plan = routerState.fallbackPlan,
                        errorBanner = "Firebase AI Logic error: ${routerState.message}",
                        onApprove = { onApprovePlan(routerState.fallbackPlan) },
                        onOpenStudio = {
                            onDismissRouter()
                            onOpenStudioWithPrompt(routerState.fallbackPlan.originalPrompt)
                        },
                        onCancel = onDismissRouter,
                    )
                }
                RouterUiState.Idle -> Unit
            }
        }
    }

    if (showLogDialog) {
        QuickLogEntryDialog(
            onDismiss = { showLogDialog = false },
            onSave = { bind, amt, label ->
                onQuickLog(bind, amt, label)
                showLogDialog = false
            },
        )
    }

    shapeDialogTarget?.let { (kind, label) ->
        ModalBottomSheet(onDismissRequest = { shapeDialogTarget = null }) {
            val currentShape = settings.shapeForWidget(kind)
            val currentPaletteId = settings.colorForWidget(kind)
            val widgetPal = remember(currentPaletteId, context) { PixelPalettes.resolve(currentPaletteId, context) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Customize $label", style = MaterialTheme.typography.headlineSmall)
                    if (currentPaletteId != "system") {
                        TextButton(onClick = { onSelectWidgetColor(kind, "system") }) {
                            Text("Reset Color")
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.widthIn(
                            max = if (kind in setOf("world_clock", "people_contacts", "now_playing", "daily_quote")) 296.dp else 150.dp
                        )
                    ) {
                        PixelWidgetPreview(
                            glanceKind = kind,
                            palette = widgetPal,
                            bindings = bindings,
                            settings = settings,
                            contacts = contacts,
                            nowPlaying = nowPlaying,
                            shapeOverride = currentShape,
                        )
                    }
                }
                Text("Shape", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ShapeSelectorRow(
                    selectedShapeId = currentShape,
                    palette = widgetPal,
                    onSelectShape = { s -> onSelectShape(kind, s) },
                )
                Text("Widget Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PaletteSelectorRow(
                    selectedPaletteId = currentPaletteId,
                    onSelectPalette = { p -> onSelectWidgetColor(kind, p) },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onApplyShapeToAll(currentShape)
                            shapeDialogTarget = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Shape to All") }
                    Button(
                        onClick = { shapeDialogTarget = null },
                        modifier = Modifier.weight(1f),
                    ) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun FloatingWidgetSlot(
    label: String,
    onShape: () -> Unit,
    onPin: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        content()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onShape) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Customize $label shape and color",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = onPin) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "Pin $label to home screen",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanReviewSheet(
    plan: RouterPlanResult,
    errorBanner: String?,
    onApprove: () -> Unit,
    onOpenStudio: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!errorBanner.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    Text("$errorBanner\nShowing offline planner fallback.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PillTag(text = plan.requestType.label)
            CapabilityBadge(level = plan.capabilityLevel)
        }
        Text(plan.title, style = MaterialTheme.typography.headlineSmall)
        Text(plan.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        plan.steps.forEachIndexed { i, step ->
            Text("${i + 1}. $step", style = MaterialTheme.typography.bodyMedium)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            if (plan.suggestedWidgetPrompt != null) {
                OutlinedButton(onClick = onOpenStudio, modifier = Modifier.weight(1f)) { Text("Studio") }
            }
            Button(onClick = onApprove, modifier = Modifier.weight(1f)) { Text("Approve") }
        }
    }
}

@Composable
private fun QuickLogEntryDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, String) -> Unit,
) {
    var selected by remember { mutableStateOf("manual.water") }
    var amountText by remember { mutableStateOf("250") }
    val options = listOf(
        "manual.water" to "Water (ml)",
        "manual.focus" to "Focus (min)",
        "manual.habit" to "Habit (+1)",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Log") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options) { (key, label) ->
                        AssistChip(
                            onClick = {
                                selected = key
                                amountText = when (key) {
                                    "manual.water" -> "250"
                                    "manual.focus" -> "25"
                                    else -> "1"
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1.0
                val lbl = when (selected) {
                    "manual.water" -> "Water (+${amt.toInt()} ml)"
                    "manual.focus" -> "Focus (+${amt.toInt()} min)"
                    else -> "Habit check-in"
                }
                onSave(selected, amt, lbl)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
