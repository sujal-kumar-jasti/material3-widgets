package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MaterialWidgetsApp
import com.example.connectors.GeocodingResult
import com.example.connectors.QuickContact
import com.example.core.capability.CapabilityRegistry
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.GoalStatus
import com.example.core.model.RouterPlanResult
import com.example.core.model.SpecValidationResult
import com.example.core.model.TriggerType
import com.example.core.model.WidgetAppearance
import com.example.core.model.WidgetBlock
import com.example.core.model.WidgetPreset
import com.example.core.model.WidgetSpec
import com.example.core.model.WidgetSpecValidator
import com.example.data.local.ActivityEventEntity
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.GoalEntity
import com.example.data.local.UserSettings
import com.example.data.local.WidgetEntity
import com.example.data.local.WidgetVersionEntity
import com.example.widgets.GlanceRefreshHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface RouterUiState {
    data object Idle : RouterUiState
    data class Loading(val progress: String) : RouterUiState
    data class PlanReady(val plan: RouterPlanResult) : RouterUiState
    data class Error(val message: String, val fallbackPlan: RouterPlanResult) : RouterUiState
}

sealed interface StudioUiState {
    data object Idle : StudioUiState
    data class Generating(val progress: String) : StudioUiState
    data class VariationsReady(val variations: List<WidgetSpec>) : StudioUiState
    data class Error(val message: String) : StudioUiState
}

data class SnackbarEvent(
    val message: String,
    val undoAction: (() -> Unit)? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MaterialWidgetsApp
    val container = app.container
    private val repo = container.repository
    private val hub = container.connectorHub
    private val ai = container.aiProvider
    private val goalEngine = container.goalEngine
    private val automationEngine = container.automationEngine

    val widgets: StateFlow<List<WidgetEntity>> = repo.widgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = repo.goals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rules: StateFlow<List<AutomationRuleEntity>> = repo.rules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityEvents: StateFlow<List<ActivityEventEntity>> = repo.activityEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bindings: StateFlow<Map<String, BindingValue>> = repo.cachedBindings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val settings: StateFlow<UserSettings> = repo.preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _connectorStatuses = MutableStateFlow<List<ConnectorStatus>>(emptyList())
    val connectorStatuses: StateFlow<List<ConnectorStatus>> = _connectorStatuses.asStateFlow()

    private val _favoriteContacts = MutableStateFlow<List<QuickContact>>(emptyList())
    val favoriteContacts: StateFlow<List<QuickContact>> = _favoriteContacts.asStateFlow()

    val nowPlaying = com.example.connectors.MediaAndAlertsListenerService.nowPlaying

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _routerState = MutableStateFlow<RouterUiState>(RouterUiState.Idle)
    val routerState: StateFlow<RouterUiState> = _routerState.asStateFlow()

    private val _studioState = MutableStateFlow<StudioUiState>(StudioUiState.Idle)
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private val _editingWidgetId = MutableStateFlow<String?>(null)
    val editingWidgetId: StateFlow<String?> = _editingWidgetId.asStateFlow()

    private val _editingSpec = MutableStateFlow<WidgetSpec?>(null)
    val editingSpec: StateFlow<WidgetSpec?> = _editingSpec.asStateFlow()

    private val _undoStack = MutableStateFlow<List<WidgetSpec>>(emptyList())
    val canUndoEdit: StateFlow<Boolean> = MutableStateFlow(false).also { flag ->
        viewModelScope.launch {
            _undoStack.collect { flag.value = it.isNotEmpty() }
        }
    }

    private val _cityResults = MutableStateFlow<List<GeocodingResult>>(emptyList())
    val cityResults: StateFlow<List<GeocodingResult>> = _cityResults.asStateFlow()

    private val _citySearching = MutableStateFlow(false)
    val citySearching: StateFlow<Boolean> = _citySearching.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private val _snackbar = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val snackbar: SharedFlow<SnackbarEvent> = _snackbar.asSharedFlow()

    init {
        viewModelScope.launch {
            repo.seedDefaultsIfEmpty()
            refreshAll(showToast = false)
        }
    }

    fun refreshAll(showToast: Boolean = false) {
        viewModelScope.launch {
            _isRefreshing.value = true
            val latest = hub.refreshAll(logEvent = showToast)
            _connectorStatuses.value = hub.getAllStatuses()
            _favoriteContacts.value = withContext(Dispatchers.IO) {
                container.contactsConnector.readFavoriteContacts(4)
            }
            automationEngine.evaluateAll(latest)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            _isRefreshing.value = false
            if (showToast) {
                emitToast("All widgets refreshed")
            }
        }
    }

    fun refreshStatuses() {
        viewModelScope.launch {
            _connectorStatuses.value = hub.getAllStatuses()
            _favoriteContacts.value = withContext(Dispatchers.IO) {
                container.contactsConnector.readFavoriteContacts(4)
            }
            hub.refreshAll(logEvent = false)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    // --- Universal Home Command Router ---
    fun submitUniversalPrompt(prompt: String, useOfflineOnly: Boolean = false) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return

        if (useOfflineOnly) {
            _routerState.value = RouterUiState.PlanReady(goalEngine.classifyOffline(cleaned))
            return
        }

        viewModelScope.launch {
            _routerState.value = RouterUiState.Loading("Classifying request…")
            val prefs = repo.preferences.current()
            val ctxSummary = if (prefs.allowContextToAi) {
                val snap = repo.getCachedBindingsSnapshot()
                snap.entries.take(6).joinToString("; ") { "${it.key}=${it.value.displayValue}" }
            } else ""

            val result = ai.routeRequest(
                userPrompt = cleaned,
                allowContext = prefs.allowContextToAi,
                optionalContextSummary = ctxSummary,
                onProgress = { msg -> _routerState.value = RouterUiState.Loading(msg) },
            )
            result.onSuccess { plan ->
                repo.preferences.incrementAiCount()
                repo.logActivity("AI", "Routed request: ${plan.requestType.label}", plan.title)
                _routerState.value = RouterUiState.PlanReady(plan)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "AI routing failed."
                repo.logActivity("AI", "Router error", msg)
                _routerState.value = RouterUiState.Error(
                    message = msg,
                    fallbackPlan = goalEngine.classifyOffline(cleaned),
                )
            }
        }
    }

    fun dismissRouter() {
        _routerState.value = RouterUiState.Idle
    }

    fun approveRouterPlan(plan: RouterPlanResult) {
        viewModelScope.launch {
            goalEngine.approveAndCreateGoal(plan)
            _routerState.value = RouterUiState.Idle
            emitToast("Added to Activity: ${plan.title}")
        }
    }

    // --- Widget Library & Pinning ---
    fun installPreset(preset: WidgetPreset) {
        viewModelScope.launch {
            repo.installPreset(preset)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("Added '${preset.title}' to Home")
        }
    }

    fun toggleWidgetHomePin(id: String) {
        viewModelScope.launch {
            repo.toggleHomePin(id)
        }
    }

    fun deleteWidget(entity: WidgetEntity) {
        viewModelScope.launch {
            repo.deleteWidget(entity.id)
            emitToast("Removed '${entity.title}'") {
                viewModelScope.launch { repo.restoreWidgetEntity(entity) }
            }
        }
    }

    fun quickLog(bindingKey: String, amount: Double? = null, label: String? = null) {
        viewModelScope.launch {
            val res = hub.quickLog(bindingKey, amount, label)
            res.onSuccess { msg ->
                GlanceRefreshHelper.updateAllWidgets(getApplication())
                emitToast(msg)
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Could not save log")
            }
        }
    }

    // --- AI Widget Studio ---
    fun generateWidgetVariations(prompt: String, styleHint: String, referenceUri: Uri? = null) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            _studioState.value = StudioUiState.Generating("Preparing prompt…")
            val bitmap = referenceUri?.let { loadScaledBitmap(it) }
            val currentJson = _editingSpec.value?.toJson(stripPersonalData = true)
            val result = ai.generateWidgetVariations(
                userPrompt = cleaned,
                styleHint = styleHint,
                currentSpecJson = currentJson,
                referenceBitmap = bitmap,
                onProgress = { msg -> _studioState.value = StudioUiState.Generating(msg) },
            )
            result.onSuccess { list ->
                repo.preferences.incrementAiCount()
                repo.logActivity("AI", "Generated ${list.size} widget designs", cleaned.take(60))
                _studioState.value = StudioUiState.VariationsReady(list)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Widget generation failed."
                repo.logActivity("AI", "Widget Studio error", msg)
                _studioState.value = StudioUiState.Error(msg)
            }
        }
    }

    fun startEditingSpec(spec: WidgetSpec, existingId: String? = null) {
        _editingWidgetId.value = existingId
        _editingSpec.value = spec
        _undoStack.value = emptyList()
    }

    fun startEditingEntity(entity: WidgetEntity) {
        val parsed = WidgetSpecValidator.parseAndValidate(
            entity.specJson,
            CapabilityRegistry.allowedWidgetBindings,
            rejectUnknownFields = false,
        )
        if (parsed is SpecValidationResult.Valid) {
            startEditingSpec(parsed.spec, entity.id)
        }
    }

    fun mutateEditingSpec(transform: (WidgetSpec) -> WidgetSpec) {
        val current = _editingSpec.value ?: return
        _undoStack.value = (_undoStack.value + current).takeLast(15)
        _editingSpec.value = transform(current)
    }

    fun undoStudioEdit() {
        val stack = _undoStack.value
        if (stack.isEmpty()) return
        _editingSpec.value = stack.last()
        _undoStack.value = stack.dropLast(1)
    }

    fun moveBlock(index: Int, delta: Int) {
        mutateEditingSpec { spec ->
            val target = index + delta
            if (index !in spec.blocks.indices || target !in spec.blocks.indices) return@mutateEditingSpec spec
            val list = spec.blocks.toMutableList()
            val item = list.removeAt(index)
            list.add(target, item)
            spec.copy(blocks = list)
        }
    }

    fun removeBlock(index: Int) {
        mutateEditingSpec { spec ->
            if (spec.blocks.size <= 1 || index !in spec.blocks.indices) return@mutateEditingSpec spec
            spec.copy(blocks = spec.blocks.toMutableList().apply { removeAt(index) })
        }
    }

    fun addBlock(block: WidgetBlock) {
        mutateEditingSpec { spec ->
            if (spec.blocks.size >= 6) return@mutateEditingSpec spec
            spec.copy(blocks = spec.blocks + block)
        }
    }

    fun saveEditingWidget(versionNote: String = "Studio edit") {
        val spec = _editingSpec.value ?: return
        viewModelScope.launch {
            val id = _editingWidgetId.value ?: UUID.randomUUID().toString()
            val glanceKind = when {
                spec.blocks.any { it.bind.startsWith("manual.") } -> "quick_log"
                spec.blocks.any { it.bind.startsWith("calendar.") } -> "agenda"
                spec.blocks.size >= 4 -> "morning"
                else -> "compact"
            }
            val saved = repo.saveWidget(
                id = id,
                spec = spec,
                glanceKind = glanceKind,
                isPinnedOnHome = true,
                versionNote = versionNote,
            )
            _editingWidgetId.value = saved.id
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("Saved '${spec.title}' to Home")
        }
    }

    fun importWidgetSpecJson(rawJson: String): String? {
        val res = WidgetSpecValidator.parseAndValidate(
            rawJson = rawJson,
            allowedBindings = CapabilityRegistry.allowedWidgetBindings,
            rejectUnknownFields = true,
        )
        return when (res) {
            is SpecValidationResult.Valid -> {
                startEditingSpec(res.spec, existingId = null)
                emitToast("Imported '${res.spec.title}'")
                null
            }
            is SpecValidationResult.Invalid -> res.errors.joinToString("\n")
        }
    }

    fun observeVersions(widgetId: String) = repo.observeWidgetVersions(widgetId)

    fun restoreVersion(version: WidgetVersionEntity) {
        val parsed = WidgetSpecValidator.parseAndValidate(
            version.specJson,
            CapabilityRegistry.allowedWidgetBindings,
            rejectUnknownFields = false,
        )
        if (parsed is SpecValidationResult.Valid) {
            mutateEditingSpec { parsed.spec }
            emitToast("Restored version: ${version.note}")
        }
    }

    fun clearStudioResults() {
        _studioState.value = StudioUiState.Idle
    }

    // --- Goals & Automations ---
    fun toggleGoalStep(goalId: String, stepIndex: Int) {
        viewModelScope.launch { goalEngine.toggleGoalStep(goalId, stepIndex) }
    }

    fun updateGoalStatus(goalId: String, status: GoalStatus) {
        viewModelScope.launch { goalEngine.updateGoalStatus(goalId, status) }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repo.deleteGoal(goalId)
            emitToast("Goal removed")
        }
    }

    fun createAutomationRule(
        name: String,
        trigger: TriggerType,
        threshold: Double,
        message: String,
    ) {
        viewModelScope.launch {
            repo.upsertRule(
                AutomationRuleEntity(
                    id = UUID.randomUUID().toString(),
                    name = name.ifBlank { trigger.label },
                    triggerType = trigger.name,
                    threshold = threshold,
                    conditionLabel = if (trigger == TriggerType.MANUAL) "Manual tap" else "${trigger.label}: ${threshold.toInt()}",
                    actionMessage = message.ifBlank { "Rule '$name' triggered" },
                    isEnabled = true,
                )
            )
            emitToast("Automation rule saved")
        }
    }

    fun toggleRuleEnabled(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            repo.upsertRule(rule.copy(isEnabled = !rule.isEnabled))
        }
    }

    fun triggerRuleManually(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            automationEngine.fireRule(rule)
            emitToast("Triggered '${rule.name}'")
        }
    }

    fun deleteRule(ruleId: String) {
        viewModelScope.launch {
            repo.deleteRule(ruleId)
            emitToast("Automation deleted")
        }
    }

    // --- Settings, Appearance, Weather City & Privacy ---
    fun updateAppearance(
        opacity: Float? = null,
        cornerRadiusDp: Int? = null,
        tintHex: String? = null,
        useDynamicColor: Boolean? = null,
        privacyMaskAll: Boolean? = null,
    ) {
        viewModelScope.launch {
            repo.preferences.updateAppearance(opacity, cornerRadiusDp, tintHex, useDynamicColor, privacyMaskAll)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun setWidgetPalette(paletteId: String) {
        viewModelScope.launch {
            repo.preferences.setWidgetPalette(paletteId)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun setWidgetColor(glanceKind: String, paletteId: String) {
        viewModelScope.launch {
            repo.preferences.setWidgetColor(glanceKind, paletteId)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun resetAllWidgetColors() {
        viewModelScope.launch {
            repo.preferences.resetAllWidgetColors()
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("All widgets reset to System Wallpaper color")
        }
    }

    fun setWidgetShape(glanceKind: String, shapeId: String) {
        viewModelScope.launch {
            repo.preferences.setWidgetShape(glanceKind, shapeId)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun setAllWidgetsShape(shapeId: String) {
        viewModelScope.launch {
            repo.preferences.setAllWidgetsShape(shapeId)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("Applied ${com.example.ui.shapes.WidgetShapeStyle.fromId(shapeId).label} shape to all widgets")
        }
    }

    fun setAutoWeatherLocation(enabled: Boolean) {
        viewModelScope.launch {
            repo.preferences.setAutoWeatherLocation(enabled)
            if (enabled) refreshWeatherNow()
        }
    }

    fun refreshWeatherNow() {
        viewModelScope.launch {
            if (hub.weather.hasCoarseLocation() && repo.preferences.current().autoWeatherLocation) {
                hub.weather.tryUseDeviceLocation()
            }
            hub.refreshConnector("weather")
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            val city = repo.preferences.current().weatherCityName
            emitToast("Weather updated for $city")
        }
    }

    fun setWorldCity(city: String, zoneId: String) {
        viewModelScope.launch {
            repo.preferences.setWorldCity(city, zoneId)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("World clock set to $city")
        }
    }

    fun toggleFocusTimer() {
        viewModelScope.launch {
            repo.preferences.toggleFocusTimer()
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun resetFocusTimer() {
        viewModelScope.launch {
            repo.preferences.resetFocusTimer()
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun sendMediaAction(action: String) {
        viewModelScope.launch {
            val ok = com.example.connectors.MediaAndAlertsListenerService.sendTransportAction(getApplication(), action)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            if (!ok) {
                emitToast("Enable Notification Access in Settings or start playback in a media app")
            }
        }
    }

    fun toggleTorch() {
        viewModelScope.launch {
            val next = !repo.preferences.current().torchEnabled
            val ok = com.example.connectors.CompassTorchManager.setTorch(getApplication(), next)
            repo.preferences.setTorchEnabled(if (ok) next else false)
            hub.refreshConnector("tools")
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast(
                when {
                    !ok -> "Flashlight unavailable on this device"
                    next -> "Flashlight on"
                    else -> "Flashlight off"
                }
            )
        }
    }

    fun shuffleQuote() {
        viewModelScope.launch {
            repo.preferences.nextQuote(com.example.connectors.DailyQuotesDeck.all.size)
            hub.refreshConnector("quote")
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun saveCompassHeading(degrees: Float, silent: Boolean = false) {
        viewModelScope.launch {
            repo.preferences.setCompassHeading(degrees)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            if (!silent) emitToast("Saved heading ${degrees.toInt()}° to Compass widget")
        }
    }

    fun setPomodoroTarget(minutes: Int) {
        viewModelScope.launch {
            repo.preferences.setPomodoroTarget(minutes)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun setPinnedContact(contact: QuickContact) {
        viewModelScope.launch {
            repo.preferences.setPinnedContact(contact.id, contact.name, contact.phone, contact.initials)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("Pinned ${contact.name} to Single Contact widget")
        }
    }

    fun readAllContactsForPicker(query: String = ""): List<QuickContact> =
        container.contactsConnector.readAllContacts(query, 80)

    fun setPhotoFrameUri(uri: String?) {
        viewModelScope.launch {
            repo.preferences.setPhotoFrameUri(uri)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast(if (uri == null) "Cleared photo frame" else "Updated Photo Frame widget")
        }
    }

    fun setDailyNote(text: String) {
        viewModelScope.launch {
            repo.preferences.setDailyNote(text)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("Saved daily note")
        }
    }

    fun toggleReminder(id: String) {
        viewModelScope.launch {
            repo.preferences.toggleReminder(id)
            GlanceRefreshHelper.updateAllWidgets(getApplication())
        }
    }

    fun updateStepsGoal(steps: Int) {
        viewModelScope.launch {
            val cur = repo.preferences.current()
            repo.preferences.setGoals(cur.waterGoalMl, steps, cur.countdownTitle)
            hub.refreshConnector("health")
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("Step goal set to $steps")
        }
    }

    fun setFrostImageUri(uri: String?) {
        viewModelScope.launch {
            repo.preferences.setFrostImageUri(uri)
            emitToast(if (uri == null) "Cleared frost image" else "Applied simulated frost background")
        }
    }

    fun setAllowContextToAi(allowed: Boolean) {
        viewModelScope.launch {
            repo.preferences.setAllowContextToAi(allowed)
            repo.logActivity("PRIVACY", "AI context sharing: ${if (allowed) "On" else "Off"}", "User preference updated")
        }
    }

    fun dismissOnboarding() {
        viewModelScope.launch { repo.preferences.dismissOnboarding() }
    }

    fun searchWeatherCities(query: String) {
        viewModelScope.launch {
            _citySearching.value = true
            val res = hub.weather.searchCities(query)
            _cityResults.value = res.getOrDefault(emptyList())
            _citySearching.value = false
        }
    }

    fun selectWeatherCity(city: GeocodingResult) {
        viewModelScope.launch {
            val label = listOfNotNull(city.name, city.admin1, city.country).distinct().take(2).joinToString(", ")
            repo.preferences.setWeatherLocation(label, city.latitude, city.longitude, autoTrack = false)
            _cityResults.value = emptyList()
            hub.refreshConnector("weather")
            GlanceRefreshHelper.updateAllWidgets(getApplication())
            emitToast("Weather set to $label")
        }
    }

    fun useDeviceLocationForWeather() {
        viewModelScope.launch {
            val res = hub.weather.tryUseDeviceLocation()
            res.onSuccess { label ->
                hub.refreshConnector("weather")
                GlanceRefreshHelper.updateAllWidgets(getApplication())
                emitToast("Weather using $label")
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Location unavailable — search a city")
            }
        }
    }

    fun updateGoalsTargets(waterMl: Int, steps: Int, countdownTitle: String) {
        viewModelScope.launch {
            repo.preferences.setGoals(waterMl, steps, countdownTitle)
            hub.refreshConnector("manual")
            hub.refreshConnector("health")
            emitToast("Updated personal targets")
        }
    }

    fun prepareExportJson() {
        viewModelScope.launch {
            _exportedJson.value = repo.exportAllDataJson()
        }
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            repo.wipeAllData()
            _editingSpec.value = null
            _editingWidgetId.value = null
            _studioState.value = StudioUiState.Idle
            _routerState.value = RouterUiState.Idle
            refreshAll(showToast = false)
            emitToast("All local data wiped and defaults restored")
        }
    }

    fun viewModelToast(message: String) {
        emitToast(message)
    }

    private fun emitToast(message: String, undo: (() -> Unit)? = null) {
        _snackbar.tryEmit(SnackbarEvent(message, undo))
    }

    private suspend fun loadScaledBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = getApplication<Application>().contentResolver
            val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(resolver, uri)
            }
            val maxDim = 1024
            val scale = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
            if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else decoded
        }.getOrNull()
    }
}
