package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.core.capability.CapabilityRegistry
import com.example.core.model.BindingValue
import com.example.core.model.BlockType
import com.example.core.model.WidgetBlock
import com.example.core.model.WidgetPresets
import com.example.core.model.WidgetSize
import com.example.core.model.WidgetSpec
import com.example.data.local.UserSettings
import com.example.ui.components.FloatingWidgetSpecPreview
import com.example.ui.components.ShapeSelectorRow
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.shapes.PixelPalettes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.viewmodel.StudioUiState
import java.util.UUID

private val STYLE_HINTS = listOf("Expressive Pastel", "Calm Minimal", "Bold Data", "Ambient Night")
private val TINT_SWATCHES = listOf("#174A52", "#214E3E", "#2B3A67", "#7A5117", "#53335B", "#263238")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateStudioScreen(
    prefillPrompt: String?,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    studioState: StudioUiState,
    editingSpec: WidgetSpec?,
    canUndo: Boolean,
    onGenerate: (String, String, Uri?) -> Unit,
    onSelectSpec: (WidgetSpec) -> Unit,
    onMutateSpec: ((WidgetSpec) -> WidgetSpec) -> Unit,
    onMoveBlock: (Int, Int) -> Unit,
    onRemoveBlock: (Int) -> Unit,
    onAddBlock: (WidgetBlock) -> Unit,
    onUndo: () -> Unit,
    onSaveWidget: (String) -> Unit,
    onImportJson: (String) -> String?,
    onClearPrefill: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = remember(context) { PixelPalettes.resolve("system", context) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var styleHint by rememberSaveable { mutableStateOf(STYLE_HINTS.first()) }
    var pickedRefUri by remember { mutableStateOf<Uri?>(null) }
    var showAddBlockDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }

    LaunchedEffect(prefillPrompt) {
        if (!prefillPrompt.isNullOrBlank()) {
            promptText = prefillPrompt
            onClearPrefill()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            pickedRefUri = uri
            if (uri != null) onToast("Attached reference screenshot")
        },
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "AI Widget Studio",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Describe any widget — AI automatically picks the best organic shape across 3 variations.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Open AI Prompt Canvas (no Card!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        label = { Text("What should float on your home screen?") },
                        placeholder = { Text("e.g., Hydration tracker + daily steps ring in soft shapes") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(26.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_prompt_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(STYLE_HINTS) { hint ->
                            FilterChip(
                                selected = styleHint == hint,
                                onClick = { styleHint = hint },
                                label = { Text(hint) },
                                shape = RoundedCornerShape(50),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("studio_attach_image_button"),
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pickedRefUri != null) "Ref attached" else "Screenshot")
                        }

                        Button(
                            onClick = { onGenerate(promptText, styleHint, pickedRefUri) },
                            enabled = promptText.isNotBlank() && studioState !is StudioUiState.Generating,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_generate_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (editingSpec != null) "Remix 3 Shapes" else "Auto-Shape 3")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.testTag("studio_import_json_button"),
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import JSON")
                        }
                        if (editingSpec == null) {
                            TextButton(onClick = { onSelectSpec(WidgetPresets.all.first().spec) }) {
                                Text("Try Morning Preset")
                            }
                        }
                    }
                }
            }

            // AI Generation State
            when (studioState) {
                is StudioUiState.Generating -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
                            Text(studioState.progress, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                is StudioUiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text(studioState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }
                is StudioUiState.VariationsReady -> {
                    item {
                        Text(
                            text = "AI-Chosen Shape Variations (tap to edit)",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(studioState.variations) { idx, spec ->
                                Column(
                                    modifier = Modifier.width(210.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FloatingWidgetSpecPreview(
                                        spec = spec,
                                        bindings = bindings,
                                        palette = palette,
                                        modifier = Modifier.testTag("studio_variation_$idx"),
                                        onClick = { onSelectSpec(spec) },
                                    )
                                    FilledTonalButton(onClick = { onSelectSpec(spec) }) {
                                        Text("Customize")
                                    }
                                }
                            }
                        }
                    }
                }
                StudioUiState.Idle -> Unit
            }

            // Live Organic Shape Editor (card-less on the canvas!)
            editingSpec?.let { spec ->
                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Live Sculptor",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row {
                            IconButton(
                                onClick = onUndo,
                                enabled = canUndo,
                                modifier = Modifier.testTag("studio_undo_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo edit", tint = MaterialTheme.colorScheme.onBackground)
                            }
                            IconButton(
                                onClick = { showJsonDialog = true },
                                modifier = Modifier.testTag("studio_inspect_json_button"),
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = "Inspect JSON spec", tint = MaterialTheme.colorScheme.onBackground)
                            }
                            IconButton(
                                onClick = {
                                    val cleanJson = spec.toJson(stripPersonalData = true)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "WidgetSpec: ${spec.title}")
                                        putExtra(Intent.EXTRA_TEXT, cleanJson)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share sanitized WidgetSpec"))
                                },
                                modifier = Modifier.testTag("studio_share_json_button"),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Share sanitized JSON", tint = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }

                // Floating live organic preview centered directly on wallpaper
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        FloatingWidgetSpecPreview(
                            spec = spec,
                            bindings = bindings,
                            palette = palette,
                            modifier = Modifier
                                .widthIn(max = 220.dp)
                                .testTag("studio_live_preview"),
                        )
                    }
                }

                // Open canvas sculptor controls (zero Card border!)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = spec.title,
                            onValueChange = { v -> onMutateSpec { it.copy(title = v.take(36)) } },
                            label = { Text("Widget title") },
                            singleLine = true,
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            WidgetSize.entries.forEachIndexed { idx, sz ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, WidgetSize.entries.size),
                                    onClick = { onMutateSpec { it.copy(size = sz) } },
                                    selected = spec.size == sz,
                                ) { Text(sz.label) }
                            }
                        }

                        Text("Organic silhouette", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ShapeSelectorRow(
                            selectedShapeId = spec.appearance.shape,
                            palette = palette,
                            onSelectShape = { key ->
                                onMutateSpec { it.copy(appearance = it.appearance.copy(shape = key)) }
                            },
                        )

                        Text("Surface tint", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TINT_SWATCHES.forEach { hex ->
                                val selected = spec.appearance.tintHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColorOrDefault(hex, MaterialTheme.colorScheme.primary))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            onMutateSpec {
                                                it.copy(appearance = it.appearance.copy(tintHex = hex, useDynamicColor = false))
                                            }
                                        }
                                )
                            }
                        }

                        Column {
                            Text(
                                "Opacity: ${(spec.appearance.opacity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = spec.appearance.opacity,
                                onValueChange = { v ->
                                    onMutateSpec { it.copy(appearance = it.appearance.copy(opacity = v)) }
                                },
                                valueRange = 0.55f..1.0f,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Mask sensitive values", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                            Switch(
                                checked = spec.appearance.privacyMasked,
                                onCheckedChange = { c ->
                                    onMutateSpec { it.copy(appearance = it.appearance.copy(privacyMasked = c)) }
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Metrics (${spec.blocks.size}/6)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                            TextButton(
                                onClick = { showAddBlockDialog = true },
                                enabled = spec.blocks.size < 6,
                                modifier = Modifier.testTag("studio_add_block_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add metric")
                            }
                        }

                        spec.blocks.forEachIndexed { idx, block ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(block.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                                    Text("${block.type.label} · ${block.bind}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onMoveBlock(idx, -1) }, enabled = idx > 0) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onBackground)
                                }
                                IconButton(onClick = { onMoveBlock(idx, 1) }, enabled = idx < spec.blocks.lastIndex) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onBackground)
                                }
                                IconButton(onClick = { onRemoveBlock(idx) }, enabled = spec.blocks.size > 1) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove metric", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        Button(
                            onClick = { onSaveWidget("Edited in Studio") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_save_widget_button"),
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save to Live Canvas")
                        }
                    }
                }
            }
        }
    }

    if (showAddBlockDialog) {
        AddBlockDialog(
            onDismiss = { showAddBlockDialog = false },
            onAdd = { block ->
                onAddBlock(block)
                showAddBlockDialog = false
            },
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import WidgetSpec JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it; errorMsg = null },
                        label = { Text("Paste WidgetSpec JSON") },
                        minLines = 5,
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    errorMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val err = onImportJson(jsonInput)
                    if (err == null) showImportDialog = false else errorMsg = err
                }) { Text("Validate & Load") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } },
        )
    }

    if (showJsonDialog && editingSpec != null) {
        AlertDialog(
            onDismissRequest = { showJsonDialog = false },
            title = { Text("Sanitized WidgetSpec JSON") },
            text = {
                Text(
                    text = editingSpec.toJson(stripPersonalData = true),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                )
            },
            confirmButton = { TextButton(onClick = { showJsonDialog = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun AddBlockDialog(
    onDismiss: () -> Unit,
    onAdd: (WidgetBlock) -> Unit,
) {
    val allowedBinds = remember { CapabilityRegistry.allowedWidgetBindings.toList().sorted() }
    var selectedBind by remember { mutableStateOf(allowedBinds.first()) }
    var selectedType by remember { mutableStateOf(BlockType.RING) }
    var label by remember { mutableStateOf("New Metric") }

    val selectableTypes = listOf(
        BlockType.NUMBER, BlockType.RING, BlockType.BAR,
        BlockType.LINE_CHART, BlockType.LIST, BlockType.STATUS_CARD,
        BlockType.CLOCK, BlockType.COUNTDOWN,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Metric") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Style", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(selectableTypes) { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.label) })
                    }
                }
                Text("Registered data source", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allowedBinds) { b ->
                        FilterChip(
                            selected = selectedBind == b,
                            onClick = {
                                selectedBind = b
                                label = b.substringAfter('.').replace('_', ' ').replaceFirstChar { it.uppercase() }
                            },
                            label = { Text(b) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onAdd(
                    WidgetBlock(
                        id = UUID.randomUUID().toString().take(6),
                        type = selectedType,
                        label = label.ifBlank { selectedType.label },
                        bind = selectedBind,
                    )
                )
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
