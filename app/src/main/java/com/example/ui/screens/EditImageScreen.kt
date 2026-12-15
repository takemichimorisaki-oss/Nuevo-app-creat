package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ModelCapabilities
import com.example.model.EditChatTurn
import com.example.model.QuickEditTemplate
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.BeforeAfterComparator
import com.example.ui.components.BrushSelectionOverlay
import com.example.ui.components.LumivoShimmerBox
import com.example.ui.components.StudioSectionLabel
import com.example.viewmodel.EditImageUiState
import com.example.viewmodel.EditOperationState

@Composable
fun EditImageScreen(
    state: EditImageUiState,
    capabilities: ModelCapabilities,
    onPickImage: (Uri) -> Unit,
    onInstructionChange: (String) -> Unit,
    onApplyQuickTemplate: (QuickEditTemplate) -> Unit,
    onToggleBrushMode: () -> Unit,
    onStrokeCompleted: (List<Offset>) -> Unit,
    onClearBrush: () -> Unit,
    onToggleCompare: () -> Unit,
    onCompareSliderChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onApplyEdit: () -> Unit,
    onDismissError: () -> Unit,
    onDownloadBitmap: (Bitmap) -> Unit,
    onSendToVideo: (Bitmap) -> Unit,
    onSaveToGallery: (Bitmap, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImage(uri)
    }

    val currentBitmap = state.currentBitmap
    if (currentBitmap == null) {
        EditEmptyState(
            onPickClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = modifier
        )
        return
    }

    val isBusy = state.operationState is EditOperationState.Loading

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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditCanvasSection(
                        state = state,
                        currentBitmap = currentBitmap,
                        capabilities = capabilities,
                        isBusy = isBusy,
                        onPickAnother = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onToggleBrushMode = onToggleBrushMode,
                        onStrokeCompleted = onStrokeCompleted,
                        onClearBrush = onClearBrush,
                        onToggleCompare = onToggleCompare,
                        onCompareSliderChange = onCompareSliderChange,
                        onUndo = onUndo,
                        onRedo = onRedo,
                        onDownloadBitmap = { onDownloadBitmap(currentBitmap) },
                        onSendToVideo = { onSendToVideo(currentBitmap) },
                        onSaveToGallery = {
                            val prompt = state.versionStack.getOrNull(state.currentVersionIndex)?.instruction ?: "Imagen editada"
                            onSaveToGallery(currentBitmap, prompt)
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditChatAndControlsSection(
                        state = state,
                        isBusy = isBusy,
                        onInstructionChange = onInstructionChange,
                        onApplyQuickTemplate = onApplyQuickTemplate,
                        onApplyEdit = onApplyEdit,
                        onDismissError = onDismissError
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "canvas") {
                    EditCanvasSection(
                        state = state,
                        currentBitmap = currentBitmap,
                        capabilities = capabilities,
                        isBusy = isBusy,
                        onPickAnother = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onToggleBrushMode = onToggleBrushMode,
                        onStrokeCompleted = onStrokeCompleted,
                        onClearBrush = onClearBrush,
                        onToggleCompare = onToggleCompare,
                        onCompareSliderChange = onCompareSliderChange,
                        onUndo = onUndo,
                        onRedo = onRedo,
                        onDownloadBitmap = { onDownloadBitmap(currentBitmap) },
                        onSendToVideo = { onSendToVideo(currentBitmap) },
                        onSaveToGallery = {
                            val prompt = state.versionStack.getOrNull(state.currentVersionIndex)?.instruction ?: "Imagen editada"
                            onSaveToGallery(currentBitmap, prompt)
                        }
                    )
                }

                item(key = "controls") {
                    EditChatAndControlsSection(
                        state = state,
                        isBusy = isBusy,
                        onInstructionChange = onInstructionChange,
                        onApplyQuickTemplate = onApplyQuickTemplate,
                        onApplyEdit = onApplyEdit,
                        onDismissError = onDismissError
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun EditEmptyState(
    onPickClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.edit_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.edit_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onPickClick,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("pick_edit_image_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.pick_image_cta))
                }
            }
        }
    }
}

@Composable
private fun EditCanvasSection(
    state: EditImageUiState,
    currentBitmap: Bitmap,
    capabilities: ModelCapabilities,
    isBusy: Boolean,
    onPickAnother: () -> Unit,
    onToggleBrushMode: () -> Unit,
    onStrokeCompleted: (List<Offset>) -> Unit,
    onClearBrush: () -> Unit,
    onToggleCompare: () -> Unit,
    onCompareSliderChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDownloadBitmap: () -> Unit,
    onSendToVideo: () -> Unit,
    onSaveToGallery: () -> Unit
) {
    // Barra superior del editor (Deshacer, Rehacer, Selección, Comparar, Cambiar)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onUndo,
            enabled = state.canUndo && !isBusy,
            modifier = Modifier
                .size(48.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .testTag("undo_edit_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = stringResource(R.string.undo_action)
            )
        }

        IconButton(
            onClick = onRedo,
            enabled = state.canRedo && !isBusy,
            modifier = Modifier
                .size(48.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .testTag("redo_edit_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = stringResource(R.string.redo_action)
            )
        }

        if (capabilities.supportsBrushSelectionEdit) {
            FilterChip(
                selected = state.isBrushMode,
                onClick = onToggleBrushMode,
                enabled = !isBusy,
                label = { Text(stringResource(R.string.brush_select_mode)) },
                leadingIcon = {
                    Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.testTag("toggle_brush_button")
            )
        }

        FilterChip(
            selected = state.isCompareMode,
            onClick = onToggleCompare,
            enabled = state.canCompare && !isBusy,
            label = { Text(stringResource(R.string.compare_before_after)) },
            leadingIcon = {
                Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier.testTag("toggle_compare_button")
        )

        OutlinedButton(
            onClick = onPickAnother,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.height(44.dp)
        ) {
            Text(stringResource(R.string.change_image_cta))
        }
    }

    // Aviso de pincel activo
    AnimatedVisibility(visible = state.isBrushMode || state.brushStrokes.isNotEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (state.brushStrokes.isEmpty()) stringResource(R.string.brush_hint)
                    else "Zona marcada (${state.brushStrokes.size} trazo(s)). Escribe qué editar ahí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
                if (state.brushStrokes.isNotEmpty()) {
                    AssistChip(
                        onClick = onClearBrush,
                        label = { Text(stringResource(R.string.brush_clear)) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }
    }

    // Lienzo principal (Cargando / Comparador / Edición + Selección)
    if (isBusy) {
        val ratio = (currentBitmap.width.toFloat() / currentBitmap.height.toFloat()).coerceIn(0.5f, 1.9f)
        LumivoShimmerBox(
            message = stringResource(R.string.applying_edit_progress),
            aspectRatio = ratio
        )
    } else if (state.isCompareMode && state.originalBitmap != null) {
        BeforeAfterComparator(
            originalBitmap = state.originalBitmap!!,
            editedBitmap = currentBitmap,
            sliderPosition = state.compareSliderPosition,
            onSliderPositionChange = onCompareSliderChange
        )
    } else {
        BrushSelectionOverlay(
            bitmap = currentBitmap,
            strokes = state.brushStrokes,
            isBrushEnabled = state.isBrushMode,
            onStrokeCompleted = onStrokeCompleted
        )
    }

    // Botones de exportación: Descargar, Enviar a video, Guardar en galería
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onDownloadBitmap,
            enabled = !isBusy,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("download_edited_button")
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.save_to_device), maxLines = 1)
        }

        OutlinedButton(
            onClick = onSendToVideo,
            enabled = !isBusy,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("send_to_video_button")
        ) {
            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("A video", maxLines = 1)
        }

        OutlinedButton(
            onClick = onSaveToGallery,
            enabled = !isBusy,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("save_to_gallery_button")
        ) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.save_to_gallery), maxLines = 1)
        }
    }
}

@Composable
private fun EditChatAndControlsSection(
    state: EditImageUiState,
    isBusy: Boolean,
    onInstructionChange: (String) -> Unit,
    onApplyQuickTemplate: (QuickEditTemplate) -> Unit,
    onApplyEdit: () -> Unit,
    onDismissError: () -> Unit
) {
    if (state.operationState is EditOperationState.Error) {
        AiErrorBanner(
            message = state.operationState.message,
            isSafetyBlocked = state.operationState.isSafetyBlocked,
            onDismiss = onDismissError
        )
    }

    // Atajos rápidos
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionLabel(text = stringResource(R.string.quick_actions_title))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(QuickEditTemplate.entries) { template ->
                AssistChip(
                    onClick = { onApplyQuickTemplate(template) },
                    enabled = !isBusy,
                    label = { Text(template.label, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }
    }

    // Historial de chat multi-turno
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioSectionLabel(text = "Chat de edición multi-turno")
                Text(
                    text = "v${state.currentVersionIndex + 1} / ${state.versionStack.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.chatHistory.takeLast(6).forEach { turn ->
                    ChatBubble(turn = turn)
                }
            }

            OutlinedTextField(
                value = state.instructionInput,
                onValueChange = onInstructionChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.edit_chat_placeholder),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_instruction_input")
            )

            Button(
                onClick = onApplyEdit,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_edit_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.apply_edit_cta),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(turn: EditChatTurn) {
    val bg = if (turn.isUser) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val align = if (turn.isUser) Alignment.End else Alignment.Start

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
        Surface(
            color = bg,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(
                1.dp,
                if (turn.isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (turn.hadSelectionMask) {
                    Text(
                        text = "• Con selección de zona aplicada",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
