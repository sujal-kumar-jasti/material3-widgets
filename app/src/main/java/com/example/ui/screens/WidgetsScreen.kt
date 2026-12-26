package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.connectors.NowPlayingSnapshot
import com.example.connectors.QuickContact
import com.example.core.model.BindingValue
import com.example.data.local.UserSettings
import com.example.ui.components.HomeScreenMockupPreview
import com.example.ui.components.PaletteSelectorRow
import com.example.ui.components.PillTag
import com.example.ui.components.PixelShowcaseItem
import com.example.ui.components.PixelWidgetCatalog
import com.example.ui.components.PixelWidgetPreview
import com.example.ui.components.ShapeSelectorRow
import com.example.ui.shapes.PixelPalettes
import com.example.ui.shapes.WidgetShapeStyle
import com.example.ui.theme.OutfitFontFamily
import com.example.widgets.WidgetPinHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsScreen(
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    contacts: List<QuickContact>,
    nowPlaying: NowPlayingSnapshot,
    onSelectShape: (String, String) -> Unit,
    onSelectWidgetColor: (String, String) -> Unit,
    onApplyShapeToAll: (String) -> Unit,
    onQuickLog: (String, Double?, String?) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onMediaAction: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onShuffleQuote: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenRoute: (String) -> Unit,
    onReadContacts: (String) -> List<QuickContact>,
    onPickContact: (QuickContact) -> Unit,
    onSetPhotoFrameUri: (String?) -> Unit,
    onSetDailyNote: (String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var selectedShapeKind by rememberSaveable { mutableStateOf(PixelWidgetCatalog.all.first().glanceKind) }
    var dragGuideWidget by remember { mutableStateOf<PixelShowcaseItem?>(null) }
    var shapeSheetWidget by remember { mutableStateOf<PixelShowcaseItem?>(null) }
    var showContactPicker by remember { mutableStateOf(false) }
    var contactQuery by remember { mutableStateOf("") }
    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf(settings.dailyNoteText) }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPerm = granted
        if (granted) showContactPicker = true
        else onToast("Allow Contacts permission to pick a person for Single Contact")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onSetPhotoFrameUri(uri.toString())
        }
    }

    val selectedShape = remember(selectedShapeKind) {
        PixelWidgetCatalog.all.firstOrNull { it.glanceKind == selectedShapeKind }
            ?: PixelWidgetCatalog.all.first()
    }

    val filteredShapes = remember(selectedCategory, searchQuery) {
        PixelWidgetCatalog.all.filter { item ->
            val catOk = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val searchOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            catOk && searchOk
        }
    }

    fun requestHomePin(item: PixelShowcaseItem) {
        val ok = WidgetPinHelper.requestPin(context, item.glanceKind, item.title)
        if (ok) {
            onToast("Confirm '${item.title}' in your launcher's Add prompt")
        } else {
            dragGuideWidget = item
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Widget Gallery",
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "31 organic & live widgets — each starts in your wallpaper color and customizes independently.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { dragGuideWidget = selectedShape },
                        modifier = Modifier.testTag("widgets_how_to_add_button"),
                    ) {
                        Icon(Icons.Outlined.HelpOutline, contentDescription = "How to add widgets", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search weather, now playing, steps, compass…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widgets_search_input"),
                )
            }

            // Live Home Screen Wallpaper Mockup
            item {
                val selectedPaletteId = settings.colorForWidget(selectedShape.glanceKind)
                val selectedPalette = remember(selectedPaletteId, context) { PixelPalettes.resolve(selectedPaletteId, context) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeScreenMockupPreview(
                        selectedItem = selectedShape,
                        palette = selectedPalette,
                        bindings = bindings,
                        settings = settings,
                        contacts = contacts,
                        modifier = Modifier.testTag("home_screen_mockup_preview"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Shape for ${selectedShape.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { onApplyShapeToAll(settings.shapeForWidget(selectedShape.glanceKind)) },
                            modifier = Modifier.testTag("apply_shape_all_button"),
                        ) {
                            Text("Shape to all")
                        }
                    }
                    ShapeSelectorRow(
                        selectedShapeId = settings.shapeForWidget(selectedShape.glanceKind),
                        palette = selectedPalette,
                        onSelectShape = { shapeId -> onSelectShape(selectedShape.glanceKind, shapeId) },
                    )
                    Text(
                        text = "Color for ${selectedShape.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PaletteSelectorRow(
                        selectedPaletteId = selectedPaletteId,
                        onSelectPalette = { paletteId ->
                            onSelectWidgetColor(selectedShape.glanceKind, paletteId)
                            onToast("${selectedShape.title} color updated")
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { requestHomePin(selectedShape) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mockup_pin_button"),
                        ) {
                            Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pin ${selectedShape.title}")
                        }
                        FilledTonalButton(
                            onClick = { dragGuideWidget = selectedShape },
                            modifier = Modifier.testTag("mockup_guide_button"),
                        ) {
                            Text("Guide")
                        }
                    }
                }
            }

            // Category filter pills
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PixelWidgetCatalog.categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("widget_cat_${cat.lowercase()}"),
                        )
                    }
                }
            }

            // Card-less floating widget gallery rows with clean hairline dividers
            items(filteredShapes, key = { it.glanceKind }) { item ->
                val isSelected = item.glanceKind == selectedShapeKind
                val itemPaletteId = settings.colorForWidget(item.glanceKind)
                val itemPalette = remember(itemPaletteId, context) { PixelPalettes.resolve(itemPaletteId, context) }
                val maxW = widgetPreviewMaxWidth(item.glanceKind, inSheet = false)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedShapeKind = item.glanceKind }
                        .testTag("shape_showcase_${item.glanceKind}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        PillTag(text = item.gridSize)
                    }

                    // Widget floats cleanly on solid Pixel surface
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.widthIn(max = maxW), contentAlignment = Alignment.Center) {
                            PixelWidgetPreview(
                                glanceKind = item.glanceKind,
                                palette = itemPalette,
                                bindings = bindings,
                                settings = settings,
                                contacts = contacts,
                                nowPlaying = nowPlaying,
                                onQuickLog = { bind, amt, lbl -> onQuickLog(bind, amt, lbl) },
                                onToggleTimer = onToggleTimer,
                                onResetTimer = onResetTimer,
                                onRefreshWeather = onOpenWeather,
                                onMediaAction = onMediaAction,
                                onToggleTorch = onToggleTorch,
                                onShuffleQuote = onShuffleQuote,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = { shapeSheetWidget = item },
                            modifier = Modifier.testTag("shape_btn_${item.glanceKind}"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = WidgetShapeStyle.fromId(settings.shapeForWidget(item.glanceKind)).label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        when (item.glanceKind) {
                            "single_contact" -> {
                                OutlinedButton(
                                    onClick = {
                                        if (hasContactsPerm) {
                                            contactQuery = ""
                                            showContactPicker = true
                                        } else {
                                            contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                        }
                                    },
                                    modifier = Modifier.testTag("pick_contact_button"),
                                ) {
                                    Icon(Icons.Outlined.PersonSearch, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Pick")
                                }
                            }
                            "photo_frame" -> {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_photo_button"),
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Photo")
                                }
                            }
                            "daily_note" -> {
                                OutlinedButton(
                                    onClick = {
                                        noteDraft = settings.dailyNoteText
                                        showNoteDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_note_button"),
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit")
                                }
                            }
                            else -> {
                                val targetRoute = virtualRouteFor(item.glanceKind)
                                if (targetRoute != null) {
                                    IconButton(
                                        onClick = { onOpenRoute(targetRoute) },
                                        modifier = Modifier.testTag("open_route_${item.glanceKind}"),
                                    ) {
                                        Icon(
                                            Icons.Outlined.OpenInNew,
                                            contentDescription = "Open ${item.title} screen",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else if (item.permissionHint != null) {
                                    OutlinedButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.testTag("shape_perm_${item.glanceKind}"),
                                    ) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(item.permissionHint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                selectedShapeKind = item.glanceKind
                                requestHomePin(item)
                            },
                            modifier = Modifier.testTag("add_home_${item.glanceKind}"),
                        ) {
                            Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pin")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }

    // Step-by-step Launcher Drag Guide Sheet
    dragGuideWidget?.let { item ->
        ModalBottomSheet(onDismissRequest = { dragGuideWidget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Add '${item.title}' to Home Screen", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Some launchers block automatic pinning or let you drag widgets directly with full resize control:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GuideStepRow("1", "Go to your Android home screen and long-press an empty spot.")
                GuideStepRow("2", "Tap Widgets from the launcher menu.")
                GuideStepRow("3", "Expand 'Material 3 Widgets' and drag '${item.title}' (${item.gridSize}) onto your page.")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { dragGuideWidget = null }, modifier = Modifier.weight(1f)) { Text("Got it") }
                    Button(
                        onClick = {
                            val ok = WidgetPinHelper.requestPin(context, item.glanceKind, item.title)
                            onToast(
                                if (ok) "Sent pin request for '${item.title}'"
                                else "Your launcher requires manual drag from the Widgets tray"
                            )
                            dragGuideWidget = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Try Pin Again") }
                }
            }
        }
    }

    // Per-Widget Shape & Color Picker Sheet
    shapeSheetWidget?.let { item ->
        ModalBottomSheet(onDismissRequest = { shapeSheetWidget = null }) {
            val currentShape = settings.shapeForWidget(item.glanceKind)
            val currentPaletteId = settings.colorForWidget(item.glanceKind)
            val itemPalette = remember(currentPaletteId, context) { PixelPalettes.resolve(currentPaletteId, context) }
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
                    Text("Customize ${item.title}", style = MaterialTheme.typography.headlineSmall)
                    if (currentPaletteId != "system") {
                        TextButton(onClick = { onSelectWidgetColor(item.glanceKind, "system") }) {
                            Text("Reset Color")
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.widthIn(
                            max = widgetPreviewMaxWidth(item.glanceKind, inSheet = true)
                        )
                    ) {
                        PixelWidgetPreview(
                            glanceKind = item.glanceKind,
                            palette = itemPalette,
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
                    palette = itemPalette,
                    onSelectShape = { shapeId -> onSelectShape(item.glanceKind, shapeId) },
                )
                Text("Widget Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PaletteSelectorRow(
                    selectedPaletteId = currentPaletteId,
                    onSelectPalette = { paletteId -> onSelectWidgetColor(item.glanceKind, paletteId) },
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
                            shapeSheetWidget = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Shape to All") }
                    Button(onClick = { shapeSheetWidget = null }, modifier = Modifier.weight(1f)) { Text("Done") }
                }
            }
        }
    }

    // Searchable Single-Contact Picker Sheet
    if (showContactPicker) {
        val pickerContacts = remember(contactQuery, hasContactsPerm) {
            if (hasContactsPerm) onReadContacts(contactQuery) else emptyList()
        }
        ModalBottomSheet(onDismissRequest = { showContactPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Pick Single Contact", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = contactQuery,
                    onValueChange = { contactQuery = it },
                    placeholder = { Text("Search name or phone…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_picker_search"),
                )
                if (pickerContacts.isEmpty()) {
                    Text(
                        text = if (hasContactsPerm) "No matching contacts found." else "Contacts permission required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(pickerContacts, key = { it.id }) { person ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onPickContact(person)
                                        showContactPicker = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = person.initials,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = person.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = person.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                if (person.isStarred) {
                                    PillTag(text = "Fav")
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.padding(bottom = 12.dp))
            }
        }
    }

    // Daily Note Editor Dialog
    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Edit Daily Note") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { if (it.length <= 240) noteDraft = it },
                    placeholder = { Text("Write a note for your home screen…") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_note_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetDailyNote(noteDraft.trim())
                        showNoteDialog = false
                    },
                    modifier = Modifier.testTag("daily_note_save_button"),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

private val WIDE_WIDGET_KINDS = setOf(
    "world_clock", "people_contacts", "now_playing", "daily_quote",
    "split_clock", "day_clock_pill", "calendar_clock_combo",
    "wide_weather", "sun_arc", "device_rings", "calendar_three_day",
    "quick_toggles", "reminders_list",
)

private val MEDIUM_SQUARE_WIDGET_KINDS = setOf(
    "clover_capture", "focus_timer", "compass_tools", "uv_dial",
    "battery_blocks", "calendar_tearoff", "single_contact",
    "photo_frame", "daily_note",
)

private fun widgetPreviewMaxWidth(glanceKind: String, inSheet: Boolean) = when (glanceKind) {
    in WIDE_WIDGET_KINDS -> if (inSheet) 296.dp else 332.dp
    "battery_pill" -> 180.dp
    in MEDIUM_SQUARE_WIDGET_KINDS -> if (inSheet) 160.dp else 168.dp
    else -> 150.dp
}

private fun virtualRouteFor(glanceKind: String): String? = when (glanceKind) {
    "pebble_weather", "wide_weather", "uv_dial", "sun_arc" -> "weather"
    "calendar_countdown", "calendar_tearoff", "calendar_three_day", "calendar_clock_combo" -> "calendar"
    "screen_bubble" -> "usage"
    "steps_ring" -> "steps"
    "compass_tools" -> "compass"
    "now_playing" -> "media_hub"
    "focus_timer", "battery_bubble", "battery_pill", "battery_blocks", "device_rings" -> "focus_battery"
    else -> null
}

@Composable
private fun GuideStepRow(stepNumber: String, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(stepNumber, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
