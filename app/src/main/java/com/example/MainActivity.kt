package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.CalendarExplorerScreen
import com.example.ui.screens.CompassSensorsScreen
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.FocusBatteryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaHubScreen
import com.example.ui.screens.PixelWeatherScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StepsAnalysisScreen
import com.example.ui.screens.UsageSotScreen
import com.example.ui.screens.WidgetsScreen
import com.example.ui.shapes.PixelPalettes
import com.example.ui.theme.Material3WidgetsTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow

private const val ROUTE_HOME = "home"
private const val ROUTE_WIDGETS = "widgets"
private const val ROUTE_CREATE = "create"
private const val ROUTE_ACTIVITY = "activity"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_WEATHER = "weather"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_USAGE = "usage"
private const val ROUTE_STEPS = "steps"
private const val ROUTE_COMPASS = "compass"
private const val ROUTE_MEDIA_HUB = "media_hub"
private const val ROUTE_FOCUS_BATTERY = "focus_battery"

private val VIRTUAL_ROUTES = setOf(
    ROUTE_WEATHER,
    ROUTE_CALENDAR,
    ROUTE_USAGE,
    ROUTE_STEPS,
    ROUTE_COMPASS,
    ROUTE_MEDIA_HUB,
    ROUTE_FOCUS_BATTERY,
)

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val iconOutlined: ImageVector,
    val iconFilled: ImageVector,
)

private val TOP_DESTINATIONS = listOf(
    NavDestination(ROUTE_HOME, R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    NavDestination(ROUTE_WIDGETS, R.string.nav_widgets, Icons.Outlined.Widgets, Icons.Filled.Widgets),
    NavDestination(ROUTE_CREATE, R.string.nav_create, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    NavDestination(ROUTE_ACTIVITY, R.string.nav_activity, Icons.Outlined.Timeline, Icons.Filled.Timeline),
)

class MainActivity : ComponentActivity() {
    private val deepLinkRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure App Check with launch intent before Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        deepLinkRoute.value = intent?.getStringExtra("open_route")

        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val pendingRoute by deepLinkRoute.collectAsStateWithLifecycle()

            Material3WidgetsTheme(dynamicColor = true) {
                Material3WidgetsAppShell(
                    vm = vm,
                    pendingRoute = pendingRoute,
                    onConsumeDeepLink = { deepLinkRoute.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("open_route")?.let { route ->
            deepLinkRoute.value = route
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Material3WidgetsAppShell(
    vm: MainViewModel,
    pendingRoute: String?,
    onConsumeDeepLink: () -> Unit,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_HOME

    val widgets by vm.widgets.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val events by vm.activityEvents.collectAsStateWithLifecycle()
    val bindings by vm.bindings.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val connectorStatuses by vm.connectorStatuses.collectAsStateWithLifecycle()
    val favoriteContacts by vm.favoriteContacts.collectAsStateWithLifecycle()
    val nowPlaying by vm.nowPlaying.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val routerState by vm.routerState.collectAsStateWithLifecycle()
    val studioState by vm.studioState.collectAsStateWithLifecycle()
    val editingSpec by vm.editingSpec.collectAsStateWithLifecycle()
    val canUndo by vm.canUndoEdit.collectAsStateWithLifecycle()
    val cityResults by vm.cityResults.collectAsStateWithLifecycle()
    val citySearching by vm.citySearching.collectAsStateWithLifecycle()
    val exportedJson by vm.exportedJson.collectAsStateWithLifecycle()

    var pendingStudioPrompt by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pendingRoute) {
        val target = pendingRoute ?: return@LaunchedEffect
        if (target in VIRTUAL_ROUTES || target == ROUTE_WIDGETS) {
            navController.navigate(target) { launchSingleTop = true }
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(Unit) {
        vm.snackbar.collect { event ->
            val res = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoAction != null) "Undo" else null,
                duration = SnackbarDuration.Short,
            )
            if (res == SnackbarResult.ActionPerformed) {
                event.undoAction?.invoke()
            }
        }
    }

    val isSettings = currentRoute == ROUTE_SETTINGS
    val isVirtualScreen = currentRoute in VIRTUAL_ROUTES

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isVirtualScreen) {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (isSettings) stringResource(R.string.nav_settings)
                                else stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        navigationIcon = {
                            if (isSettings) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("settings_back_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                                }
                            }
                        },
                        actions = {
                            if (!isSettings) {
                                IconButton(
                                    onClick = { navController.navigate(ROUTE_SETTINGS) },
                                    modifier = Modifier.testTag("top_settings_button"),
                                ) {
                                    Icon(Icons.Outlined.Settings, contentDescription = "Settings and Privacy")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && !isSettings && !isVirtualScreen) {
                    NavigationBar {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(dest.route) {
                                            popUpTo(ROUTE_HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isVirtualScreen) androidx.compose.foundation.layout.PaddingValues(0.dp) else innerPadding),
            ) {
                if (useNavRail && !isSettings && !isVirtualScreen) {
                    NavigationRail {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(dest.route) {
                                            popUpTo(ROUTE_HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f),
                ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                widgets = widgets,
                                goals = goals,
                                bindings = bindings,
                                settings = settings,
                                connectorStatuses = connectorStatuses,
                                contacts = favoriteContacts,
                                nowPlaying = nowPlaying,
                                isRefreshing = isRefreshing,
                                routerState = routerState,
                                onSubmitPrompt = vm::submitUniversalPrompt,
                                onDismissRouter = vm::dismissRouter,
                                onApprovePlan = vm::approveRouterPlan,
                                onOpenStudioWithPrompt = { prompt ->
                                    pendingStudioPrompt = prompt
                                    navController.navigate(ROUTE_CREATE) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onEditWidget = { entity ->
                                    vm.startEditingEntity(entity)
                                    navController.navigate(ROUTE_CREATE) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onDeleteWidget = vm::deleteWidget,
                                onQuickLog = vm::quickLog,
                                onToggleTimer = vm::toggleFocusTimer,
                                onResetTimer = vm::resetFocusTimer,
                                onMediaAction = vm::sendMediaAction,
                                onToggleTorch = vm::toggleTorch,
                                onShuffleQuote = vm::shuffleQuote,
                                onSelectShape = vm::setWidgetShape,
                                onSelectWidgetColor = vm::setWidgetColor,
                                onApplyShapeToAll = vm::setAllWidgetsShape,
                                onOpenWeather = { navController.navigate(ROUTE_WEATHER) { launchSingleTop = true } },
                                onOpenWidgets = {
                                    navController.navigate(ROUTE_WIDGETS) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenActivity = {
                                    navController.navigate(ROUTE_ACTIVITY) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                onRefreshAll = { vm.refreshAll(showToast = true) },
                                onDismissOnboarding = vm::dismissOnboarding,
                                onToast = { msg -> vm.viewModelToast(msg) },
                            )
                        }

                        composable(ROUTE_WIDGETS) {
                            WidgetsScreen(
                                bindings = bindings,
                                settings = settings,
                                contacts = favoriteContacts,
                                nowPlaying = nowPlaying,
                                onSelectShape = vm::setWidgetShape,
                                onSelectWidgetColor = vm::setWidgetColor,
                                onApplyShapeToAll = vm::setAllWidgetsShape,
                                onQuickLog = vm::quickLog,
                                onToggleTimer = vm::toggleFocusTimer,
                                onResetTimer = vm::resetFocusTimer,
                                onMediaAction = vm::sendMediaAction,
                                onToggleTorch = vm::toggleTorch,
                                onShuffleQuote = vm::shuffleQuote,
                                onOpenWeather = { navController.navigate(ROUTE_WEATHER) { launchSingleTop = true } },
                                onOpenRoute = { route -> navController.navigate(route) { launchSingleTop = true } },
                                onReadContacts = vm::readAllContactsForPicker,
                                onPickContact = vm::setPinnedContact,
                                onSetPhotoFrameUri = vm::setPhotoFrameUri,
                                onSetDailyNote = vm::setDailyNote,
                                onToggleReminder = vm::toggleReminder,
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                onToast = { msg -> vm.viewModelToast(msg) },
                            )
                        }

                        composable(ROUTE_CREATE) {
                            CreateStudioScreen(
                                prefillPrompt = pendingStudioPrompt,
                                bindings = bindings,
                                settings = settings,
                                studioState = studioState,
                                editingSpec = editingSpec,
                                canUndo = canUndo,
                                onGenerate = vm::generateWidgetVariations,
                                onSelectSpec = { spec -> vm.startEditingSpec(spec) },
                                onMutateSpec = vm::mutateEditingSpec,
                                onMoveBlock = vm::moveBlock,
                                onRemoveBlock = vm::removeBlock,
                                onAddBlock = vm::addBlock,
                                onUndo = vm::undoStudioEdit,
                                onSaveWidget = vm::saveEditingWidget,
                                onImportJson = vm::importWidgetSpecJson,
                                onClearPrefill = { pendingStudioPrompt = null },
                                onToast = { msg -> vm.viewModelToast(msg) },
                            )
                        }

                        composable(ROUTE_ACTIVITY) {
                            ActivityScreen(
                                goals = goals,
                                rules = rules,
                                events = events,
                                onToggleGoalStep = vm::toggleGoalStep,
                                onUpdateGoalStatus = vm::updateGoalStatus,
                                onDeleteGoal = vm::deleteGoal,
                                onCreateRule = vm::createAutomationRule,
                                onToggleRule = vm::toggleRuleEnabled,
                                onTriggerRule = vm::triggerRuleManually,
                                onDeleteRule = vm::deleteRule,
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                connectorStatuses = connectorStatuses,
                                cityResults = cityResults,
                                citySearching = citySearching,
                                exportedJson = exportedJson,
                                onBack = { navController.popBackStack() },
                                onRefreshStatuses = vm::refreshStatuses,
                                onUpdateAppearance = vm::updateAppearance,
                                onResetAllColors = vm::resetAllWidgetColors,
                                onApplyShapeToAll = vm::setAllWidgetsShape,
                                onToggleAutoWeatherLoc = vm::setAutoWeatherLocation,
                                onSelectWorldCity = vm::setWorldCity,
                                onSetFrostUri = vm::setFrostImageUri,
                                onSetAllowContextAi = vm::setAllowContextToAi,
                                onSearchCity = vm::searchWeatherCities,
                                onSelectCity = vm::selectWeatherCity,
                                onUseDeviceLocation = vm::useDeviceLocationForWeather,
                                onPrepareExport = vm::prepareExportJson,
                                onClearExport = vm::clearExportedJson,
                                onWipeAllData = vm::wipeAllLocalData,
                                onToast = { msg -> vm.viewModelToast(msg) },
                            )
                        }

                        composable(ROUTE_WEATHER) {
                            PixelWeatherScreen(
                                settings = settings,
                                bindings = bindings,
                                palette = remember(settings.colorForWidget("pebble_weather"), context) {
                                    PixelPalettes.resolve(settings.colorForWidget("pebble_weather"), context)
                                },
                                cityResults = cityResults,
                                citySearching = citySearching,
                                isRefreshing = isRefreshing,
                                onBack = { navController.popBackStack() },
                                onRefreshWeather = vm::refreshWeatherNow,
                                onUseDeviceLocation = vm::useDeviceLocationForWeather,
                                onSearchCity = vm::searchWeatherCities,
                                onSelectCity = vm::selectWeatherCity,
                                onSelectWeatherShape = { shapeId -> vm.setWidgetShape("pebble_weather", shapeId) },
                                onSelectWeatherColor = { paletteId -> vm.setWidgetColor("pebble_weather", paletteId) },
                            )
                        }

                        composable(ROUTE_CALENDAR) {
                            CalendarExplorerScreen(
                                calendarConnector = vm.container.calendarConnector,
                                onBack = { navController.popBackStack() },
                                onRefreshCalendar = { vm.refreshAll(showToast = false) },
                            )
                        }

                        composable(ROUTE_USAGE) {
                            UsageSotScreen(
                                usageConnector = vm.container.usageConnector,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(ROUTE_STEPS) {
                            StepsAnalysisScreen(
                                healthConnector = vm.container.healthConnector,
                                bindings = bindings,
                                settings = settings,
                                onUpdateGoal = vm::updateStepsGoal,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(ROUTE_COMPASS) {
                            CompassSensorsScreen(
                                torchEnabled = settings.torchEnabled,
                                onToggleTorch = vm::toggleTorch,
                                onSyncHeadingToWidget = { deg, silent -> vm.saveCompassHeading(deg, silent) },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(ROUTE_MEDIA_HUB) {
                            MediaHubScreen(
                                nowPlaying = nowPlaying,
                                bluetoothConnector = vm.container.bluetoothConnector,
                                onMediaAction = vm::sendMediaAction,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(ROUTE_FOCUS_BATTERY) {
                            FocusBatteryScreen(
                                settings = settings,
                                deviceConnector = vm.container.deviceConnector,
                                bluetoothConnector = vm.container.bluetoothConnector,
                                onToggleTimer = vm::toggleFocusTimer,
                                onResetTimer = vm::resetFocusTimer,
                                onSetPomodoroTarget = vm::setPomodoroTarget,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
}
