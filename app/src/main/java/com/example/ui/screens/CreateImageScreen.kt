package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ModelCapabilities
import com.example.ai.ModelConfig
import com.example.model.AspectRatioOption
import com.example.model.CameraLightPreset
import com.example.model.ContentTypePreset
import com.example.model.GeneratedImageVariant
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.LumivoShimmerBox
import com.example.ui.components.StudioSectionLabel
import com.example.viewmodel.CreateImageUiState
import com.example.viewmodel.ImageGenerationState

@Composable
fun CreateImageScreen(
    state: CreateImageUiState,
    capabilities: ModelCapabilities,
    onPromptChange: (String) -> Unit,
    onAspectRatioChange: (AspectRatioOption) -> Unit,
    onContentTypeChange: (ContentTypePreset) -> Unit,
    onCameraLightChange: (CameraLightPreset) -> Unit,
    onVariantCountChange: (Int) -> Unit,
    onToggleProModel: (Boolean) -> Unit,
    onAddReferences: (List<android.net.Uri>) -> Unit,
    onRemoveReference: (String) -> Unit,
    onEnhancePrompt: () -> Unit,
    onSurpriseMe: () -> Unit,
    onGenerate: () -> Unit,
    onDismissError: () -> Unit,
    onEditVariant: (GeneratedImageVariant) -> Unit,
    onDownloadBitmap: (Bitmap) -> Unit,
    onSaveVariant: (GeneratedImageVariant) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val remainingSlots = (ModelConfig.MAX_REFERENCE_IMAGES - state.referenceImages.size).coerceAtLeast(1)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = remainingSlots)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddReferences(uris)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CreateControlsColumn(
                        state = state,
                        capabilities = capabilities,
                        onPromptChange = onPromptChange,
                        onAspectRatioChange = onAspectRatioChange,
                        onContentTypeChange = onContentTypeChange,
                        onCameraLightChange = onCameraLightChange,
                        onVariantCountChange = onVariantCountChange,
                        onToggleProModel = onToggleProModel,
                        onPickReferences = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveReference = onRemoveReference,
                        onEnhancePrompt = onEnhancePrompt,
                        onSurpriseMe = onSurpriseMe,
                        onGenerate = onGenerate
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CreateResultsPanel(
                        state = state,
                        onDismissError = onDismissError,
                        onEditVariant = onEditVariant,
                        onDownloadBitmap = onDownloadBitmap,
                        onSaveVariant = onSaveVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "controls") {
                    CreateControlsColumn(
                        state = state,
                        capabilities = capabilities,
                        onPromptChange = onPromptChange,
                        onAspectRatioChange = onAspectRatioChange,
                        onContentTypeChange = onContentTypeChange,
                        onCameraLightChange = onCameraLightChange,
                        onVariantCountChange = onVariantCountChange,
                        onToggleProModel = onToggleProModel,
                        onPickReferences = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveReference = onRemoveReference,
                        onEnhancePrompt = onEnhancePrompt,
                        onSurpriseMe = onSurpriseMe,
                        onGenerate = onGenerate
                    )
                }

                item(key = "results") {
                    CreateResultsPanel(
                        state = state,
                        onDismissError = onDismissError,
                        onEditVariant = onEditVariant,
                        onDownloadBitmap = onDownloadBitmap,
                        onSaveVariant = onSaveVariant
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateControlsColumn(
    state: CreateImageUiState,
    capabilities: ModelCapabilities,
    onPromptChange: (String) -> Unit,
    onAspectRatioChange: (AspectRatioOption) -> Unit,
    onContentTypeChange: (ContentTypePreset) -> Unit,
    onCameraLightChange: (CameraLightPreset) -> Unit,
    onVariantCountChange: (Int) -> Unit,
    onToggleProModel: (Boolean) -> Unit,
    onPickReferences: () -> Unit,
    onRemoveReference: (String) -> Unit,
    onEnhancePrompt: () -> Unit,
    onSurpriseMe: () -> Unit,
    onGenerate: () -> Unit
) {
    var showAllContentPresets by remember { mutableStateOf(false) }
    var showAdvancedCapabilities by remember { mutableStateOf(false) }
    val isBusy = state.generationState is ImageGenerationState.Loading

    // Prompt Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioSectionLabel(text = stringResource(R.string.create_prompt_label))

            OutlinedTextField(
                value = state.prompt,
                onValueChange = onPromptChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.create_prompt_placeholder),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                minLines = 4,
                maxLines = 7,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_prompt_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onEnhancePrompt,
                    enabled = !isBusy && !state.isEnhancingPrompt && !state.isGeneratingSurprise,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("enhance_prompt_button")
                ) {
                    if (state.isEnhancingPrompt) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.enhancing_prompt), maxLines = 1)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.enhance_prompt), maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onSurpriseMe,
                    enabled = !isBusy && !state.isEnhancingPrompt && !state.isGeneratingSurprise,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("surprise_me_button")
                ) {
                    if (state.isGeneratingSurprise) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.surprise_me),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Relación de aspecto
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionLabel(text = stringResource(R.string.aspect_ratio_title))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AspectRatioOption.entries.forEach { option ->
                val selected = state.aspectRatio == option
                FilterChip(
                    selected = selected,
                    onClick = { onAspectRatioChange(option) },
                    label = {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(
                                    width = (14f * option.ratioValue.coerceAtMost(1.4f)).dp,
                                    height = (14f / option.ratioValue.coerceAtLeast(0.75f)).dp
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(2.dp)
                                )
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("aspect_chip_${option.label}")
                )
            }
        }
    }

    // Tipo de contenido (24 presets)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StudioSectionLabel(
                text = "${stringResource(R.string.content_type_title)} (${ContentTypePreset.entries.size})"
            )
            Text(
                text = if (showAllContentPresets) "Compactar" else "Ver todos",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { showAllContentPresets = !showAllContentPresets }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        if (showAllContentPresets) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContentTypePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = state.contentType == preset,
                        onClick = { onContentTypeChange(preset) },
                        label = { Text(preset.label, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ContentTypePreset.entries) { preset ->
                    FilterChip(
                        selected = state.contentType == preset,
                        onClick = { onContentTypeChange(preset) },
                        label = { Text(preset.label, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }
        }
    }

    // Cámara e iluminación
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            StudioSectionLabel(text = stringResource(R.string.camera_light_title))
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CameraLightPreset.entries) { preset ->
                FilterChip(
                    selected = state.cameraLight == preset,
                    onClick = { onCameraLightChange(preset) },
                    label = { Text(preset.label, style = MaterialTheme.typography.bodySmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }

    // Referencias (hasta 14)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StudioSectionLabel(
                    text = stringResource(R.string.references_title, state.referenceImages.size)
                )
                OutlinedButton(
                    onClick = onPickReferences,
                    enabled = !isBusy && state.referenceImages.size < ModelConfig.MAX_REFERENCE_IMAGES,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_references_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.add_references))
                }
            }

            if (state.referenceImages.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.referenceImages, key = { it.id }) { ref ->
                        Box(modifier = Modifier.size(74.dp)) {
                            Image(
                                bitmap = ref.bitmap.asImageBitmap(),
                                contentDescription = "Imagen de referencia",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(MaterialTheme.shapes.small)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(28.dp)
                                    .clickable { onRemoveReference(ref.id) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.remove_reference),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Variantes (1..4) y Opciones avanzadas (Detección de capacidades)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StudioSectionLabel(text = stringResource(R.string.variants_title))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..ModelConfig.MAX_VARIANTS).forEach { count ->
                        val selected = state.variantCount == count
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(enabled = !isBusy) { onVariantCountChange(count) }
                                .testTag("variant_count_$count")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { showAdvancedCapabilities = !showAdvancedCapabilities }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.capabilities_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (showAdvancedCapabilities) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = showAdvancedCapabilities) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Modo Nano Banana Pro (${ModelConfig.IMAGE_PRO_MODEL_ID})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Mayor fidelidad para texto en pósters y productos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.useProModel,
                            onCheckedChange = onToggleProModel,
                            enabled = !isBusy
                        )
                    }

                    // Detección de capacidades: Fondo transparente y SVG
                    CapabilityDisabledRow(
                        label = stringResource(R.string.transparent_bg_label),
                        enabled = capabilities.supportsTransparentBackground,
                        modelId = capabilities.activeImageModelId
                    )
                    CapabilityDisabledRow(
                        label = stringResource(R.string.svg_output_label),
                        enabled = capabilities.supportsSvgOutput,
                        modelId = capabilities.activeImageModelId
                    )
                }
            }
        }
    }

    Button(
        onClick = onGenerate,
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("generate_images_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.generate_images_cta, state.variantCount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CapabilityDisabledRow(
    label: String,
    enabled: Boolean,
    modelId: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!enabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.capability_unavailable_hint, modelId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = false,
                onCheckedChange = {},
                enabled = enabled
            )
        }
    }
}

@Composable
private fun CreateResultsPanel(
    state: CreateImageUiState,
    onDismissError: () -> Unit,
    onEditVariant: (GeneratedImageVariant) -> Unit,
    onDownloadBitmap: (Bitmap) -> Unit,
    onSaveVariant: (GeneratedImageVariant) -> Unit
) {
    when (val genState = state.generationState) {
        is ImageGenerationState.Idle -> {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero_1797294190472),
                        contentDescription = "Estudio creativo Lumivo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Lienzo listo para crear",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Elige un estilo, añade referencias si lo deseas y genera hasta 4 variantes comparables con ${ModelConfig.IMAGE_MODEL_ID}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        is ImageGenerationState.Loading -> {
            LumivoShimmerBox(
                message = stringResource(
                    R.string.generating_images_progress,
                    genState.currentVariant,
                    genState.totalVariants
                ),
                aspectRatio = state.aspectRatio.ratioValue
            )
        }

        is ImageGenerationState.Error -> {
            AiErrorBanner(
                message = genState.message,
                isSafetyBlocked = genState.isSafetyBlocked,
                onDismiss = onDismissError
            )
        }

        is ImageGenerationState.Success -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSectionLabel(
                    text = "Resultados generados (${genState.variants.size})"
                )
                genState.variants.forEach { variant ->
                    GeneratedVariantCard(
                        variant = variant,
                        onEdit = { onEditVariant(variant) },
                        onDownload = { onDownloadBitmap(variant.bitmap) },
                        onSave = { onSaveVariant(variant) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratedVariantCard(
    variant: GeneratedImageVariant,
    onEdit: () -> Unit,
    onDownload: () -> Unit,
    onSave: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("variant_card_${variant.index}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = stringResource(R.string.variant_badge, variant.index),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${variant.aspectRatio.label} · ${variant.contentType.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Image(
                bitmap = variant.bitmap.asImageBitmap(),
                contentDescription = "Variante generada ${variant.index}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(variant.aspectRatio.ratioValue.coerceIn(0.5f, 1.9f))
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_variant_button_${variant.index}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.send_to_editor), maxLines = 1)
                }

                OutlinedButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.save_to_device), maxLines = 1)
                }

                IconButton(
                    onClick = onSave,
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = stringResource(R.string.save_to_gallery),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
