package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.FirebaseAiRepository
import com.example.ai.ModelCapabilities
import com.example.ai.ModelConfig
import com.example.model.AspectRatioOption
import com.example.model.BrushStroke
import com.example.model.CameraLightPreset
import com.example.model.ContentTypePreset
import com.example.model.EditChatTurn
import com.example.model.EditVersion
import com.example.model.GeneratedImageVariant
import com.example.model.QuickEditTemplate
import com.example.model.ReferenceImageItem
import com.example.util.ImageMediaHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ImageGenerationState {
    data object Idle : ImageGenerationState
    data class Loading(val currentVariant: Int, val totalVariants: Int) : ImageGenerationState
    data class Success(val variants: List<GeneratedImageVariant>) : ImageGenerationState
    data class Error(val message: String, val isSafetyBlocked: Boolean = false) : ImageGenerationState
}

sealed interface EditOperationState {
    data object Idle : EditOperationState
    data object Loading : EditOperationState
    data class Error(val message: String, val isSafetyBlocked: Boolean = false) : EditOperationState
}

data class SessionSavedCreation(
    val id: String,
    val bitmap: Bitmap,
    val prompt: String,
    val sourceLabel: String
)

data class CreateImageUiState(
    val prompt: String = "",
    val aspectRatio: AspectRatioOption = AspectRatioOption.SQUARE_1_1,
    val contentType: ContentTypePreset = ContentTypePreset.FOTORREALISTA,
    val cameraLight: CameraLightPreset = CameraLightPreset.SIN_PREFERENCIA,
    val variantCount: Int = 1,
    val useProModel: Boolean = false,
    val referenceImages: List<ReferenceImageItem> = emptyList(),
    val isEnhancingPrompt: Boolean = false,
    val isGeneratingSurprise: Boolean = false,
    val generationState: ImageGenerationState = ImageGenerationState.Idle
)

data class EditImageUiState(
    val versionStack: List<EditVersion> = emptyList(),
    val currentVersionIndex: Int = -1,
    val chatHistory: List<EditChatTurn> = emptyList(),
    val instructionInput: String = "",
    val isBrushMode: Boolean = false,
    val brushStrokes: List<BrushStroke> = emptyList(),
    val isCompareMode: Boolean = false,
    val compareSliderPosition: Float = 0.5f,
    val useProModel: Boolean = false,
    val operationState: EditOperationState = EditOperationState.Idle
) {
    val currentBitmap: Bitmap?
        get() = versionStack.getOrNull(currentVersionIndex)?.bitmap

    val originalBitmap: Bitmap?
        get() = versionStack.firstOrNull()?.bitmap

    val canUndo: Boolean
        get() = currentVersionIndex > 0

    val canRedo: Boolean
        get() = currentVersionIndex in 0 until (versionStack.size - 1)

    val canCompare: Boolean
        get() = versionStack.size > 1
}

class LumivoStudioViewModel(
    private val aiRepository: FirebaseAiRepository = FirebaseAiRepository()
) : ViewModel() {

    val capabilities: ModelCapabilities = aiRepository.capabilities

    private val _sessionGenerations = MutableStateFlow(0)
    val sessionGenerations: StateFlow<Int> = _sessionGenerations.asStateFlow()

    private val _sessionSavedCreations = MutableStateFlow<List<SessionSavedCreation>>(emptyList())
    val sessionSavedCreations: StateFlow<List<SessionSavedCreation>> = _sessionSavedCreations.asStateFlow()

    private val _pendingVideoSeedBitmap = MutableStateFlow<Bitmap?>(null)
    val pendingVideoSeedBitmap: StateFlow<Bitmap?> = _pendingVideoSeedBitmap.asStateFlow()

    private val _createState = MutableStateFlow(CreateImageUiState())
    val createState: StateFlow<CreateImageUiState> = _createState.asStateFlow()

    private val _editState = MutableStateFlow(EditImageUiState())
    val editState: StateFlow<EditImageUiState> = _editState.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    // --- CREAR IMAGEN ---

    fun updatePrompt(text: String) {
        _createState.update { it.copy(prompt = text) }
    }

    fun updateAspectRatio(option: AspectRatioOption) {
        _createState.update { it.copy(aspectRatio = option) }
    }

    fun updateContentType(preset: ContentTypePreset) {
        _createState.update { it.copy(contentType = preset) }
    }

    fun updateCameraLight(preset: CameraLightPreset) {
        _createState.update { it.copy(cameraLight = preset) }
    }

    fun updateVariantCount(count: Int) {
        _createState.update { it.copy(variantCount = count.coerceIn(1, ModelConfig.MAX_VARIANTS)) }
    }

    fun toggleProModel(usePro: Boolean) {
        _createState.update { it.copy(useProModel = usePro) }
    }

    fun addReferenceImages(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val currentList = _createState.value.referenceImages
            val remainingSlots = (ModelConfig.MAX_REFERENCE_IMAGES - currentList.size).coerceAtLeast(0)
            if (remainingSlots == 0) {
                _toastMessages.tryEmit("Ya alcanzaste el máximo de ${ModelConfig.MAX_REFERENCE_IMAGES} imágenes de referencia.")
                return@launch
            }
            val newItems = uris.take(remainingSlots).mapNotNull { uri ->
                val bmp = ImageMediaHelper.loadScaledBitmap(context, uri, maxDimension = 768)
                bmp?.let {
                    ReferenceImageItem(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        bitmap = it
                    )
                }
            }
            if (newItems.isEmpty()) {
                _toastMessages.tryEmit("No se pudieron cargar las imágenes seleccionadas.")
            } else {
                _createState.update { state ->
                    state.copy(
                        referenceImages = (state.referenceImages + newItems)
                            .take(ModelConfig.MAX_REFERENCE_IMAGES)
                    )
                }
            }
        }
    }

    fun removeReferenceImage(id: String) {
        _createState.update { state ->
            state.copy(referenceImages = state.referenceImages.filterNot { it.id == id })
        }
    }

    fun enhancePrompt() {
        val current = _createState.value
        val idea = current.prompt.trim()
        if (idea.isEmpty()) {
            _toastMessages.tryEmit("Escribe primero una idea corta para poder mejorarla.")
            return
        }
        viewModelScope.launch {
            _createState.update { it.copy(isEnhancingPrompt = true) }
            try {
                val improved = aiRepository.enhancePrompt(
                    shortIdea = idea,
                    contentType = current.contentType,
                    cameraLight = current.cameraLight
                )
                _createState.update { it.copy(prompt = improved, isEnhancingPrompt = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = aiRepository.mapErrorToSpanish(e)
                _createState.update { it.copy(isEnhancingPrompt = false) }
                _toastMessages.tryEmit(err.message)
            }
        }
    }

    fun generateSurprisePrompt() {
        val current = _createState.value
        viewModelScope.launch {
            _createState.update { it.copy(isGeneratingSurprise = true) }
            try {
                val surprise = aiRepository.generateSurprisePrompt(current.contentType)
                _createState.update { it.copy(prompt = surprise, isGeneratingSurprise = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = aiRepository.mapErrorToSpanish(e)
                _createState.update { it.copy(isGeneratingSurprise = false) }
                _toastMessages.tryEmit(err.message)
            }
        }
    }

    fun generateImages() {
        val snapshot = _createState.value
        val basePrompt = snapshot.prompt.trim()
        if (basePrompt.isEmpty()) {
            _createState.update {
                it.copy(
                    generationState = ImageGenerationState.Error(
                        message = "Describe primero qué imagen deseas crear."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            val total = snapshot.variantCount
            val refBitmaps = snapshot.referenceImages.map { it.bitmap }
            val modelId = if (snapshot.useProModel) ModelConfig.IMAGE_PRO_MODEL_ID else ModelConfig.IMAGE_MODEL_ID
            val generated = mutableListOf<GeneratedImageVariant>()

            try {
                for (idx in 0 until total) {
                    _createState.update {
                        it.copy(generationState = ImageGenerationState.Loading(idx + 1, total))
                    }
                    val composedPrompt = aiRepository.composeGenerationPrompt(
                        userPrompt = basePrompt,
                        contentType = snapshot.contentType,
                        cameraLight = snapshot.cameraLight,
                        referenceCount = refBitmaps.size,
                        variantIndex = idx,
                        totalVariants = total
                    )
                    val bitmap = aiRepository.generateImageVariant(
                        finalPrompt = composedPrompt,
                        aspectRatio = snapshot.aspectRatio,
                        referenceBitmaps = refBitmaps,
                        useProModel = snapshot.useProModel
                    )
                    generated += GeneratedImageVariant(
                        id = UUID.randomUUID().toString(),
                        index = idx + 1,
                        bitmap = bitmap,
                        finalPrompt = composedPrompt,
                        aspectRatio = snapshot.aspectRatio,
                        contentType = snapshot.contentType,
                        cameraLight = snapshot.cameraLight,
                        modelUsed = modelId
                    )
                    _sessionGenerations.update { it + 1 }
                }

                _createState.update {
                    it.copy(generationState = ImageGenerationState.Success(generated))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generated.isNotEmpty()) {
                    _createState.update {
                        it.copy(generationState = ImageGenerationState.Success(generated))
                    }
                    val err = aiRepository.mapErrorToSpanish(e)
                    _toastMessages.tryEmit("Se generaron ${generated.size} de $total variantes. ${err.message}")
                } else {
                    val err = aiRepository.mapErrorToSpanish(e)
                    _createState.update {
                        it.copy(
                            generationState = ImageGenerationState.Error(
                                message = err.message,
                                isSafetyBlocked = err.isSafetyBlocked
                            )
                        )
                    }
                }
            }
        }
    }

    fun dismissCreateError() {
        _createState.update {
            if (it.generationState is ImageGenerationState.Error) {
                it.copy(generationState = ImageGenerationState.Idle)
            } else {
                it
            }
        }
    }

    // --- EDITAR IMAGEN ---

    fun loadImageIntoEditor(bitmap: Bitmap, sourceDescription: String) {
        val initialVersion = EditVersion(
            id = UUID.randomUUID().toString(),
            bitmap = bitmap,
            instruction = sourceDescription
        )
        _editState.value = EditImageUiState(
            versionStack = listOf(initialVersion),
            currentVersionIndex = 0,
            chatHistory = listOf(
                EditChatTurn(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = "Imagen cargada ($sourceDescription). Escribe una instrucción, usa un atajo o activa la selección táctil."
                )
            )
        )
    }

    fun pickImageForEditor(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = ImageMediaHelper.loadScaledBitmap(context, uri, maxDimension = 1280)
            if (bitmap != null) {
                loadImageIntoEditor(bitmap, "Imagen del dispositivo")
            } else {
                _toastMessages.tryEmit("No se pudo abrir la imagen seleccionada.")
            }
        }
    }

    fun updateEditInstruction(text: String) {
        _editState.update { it.copy(instructionInput = text) }
    }

    fun applyQuickEditTemplate(template: QuickEditTemplate) {
        _editState.update { it.copy(instructionInput = template.promptTemplate) }
    }

    fun toggleBrushMode() {
        _editState.update {
            it.copy(
                isBrushMode = !it.isBrushMode,
                isCompareMode = false
            )
        }
    }

    fun addBrushStroke(points: List<Offset>) {
        if (points.isEmpty()) return
        _editState.update { state ->
            state.copy(brushStrokes = state.brushStrokes + BrushStroke(normalizedPoints = points))
        }
    }

    fun clearBrushStrokes() {
        _editState.update { it.copy(brushStrokes = emptyList()) }
    }

    fun toggleCompareMode() {
        _editState.update { state ->
            if (!state.canCompare) return@update state
            state.copy(
                isCompareMode = !state.isCompareMode,
                isBrushMode = false
            )
        }
    }

    fun updateCompareSlider(position: Float) {
        _editState.update { it.copy(compareSliderPosition = position.coerceIn(0.05f, 0.95f)) }
    }

    fun undoEdit() {
        _editState.update { state ->
            if (!state.canUndo) state else state.copy(
                currentVersionIndex = state.currentVersionIndex - 1,
                brushStrokes = emptyList(),
                operationState = EditOperationState.Idle
            )
        }
    }

    fun redoEdit() {
        _editState.update { state ->
            if (!state.canRedo) state else state.copy(
                currentVersionIndex = state.currentVersionIndex + 1,
                brushStrokes = emptyList(),
                operationState = EditOperationState.Idle
            )
        }
    }

    fun applyEdit() {
        val snapshot = _editState.value
        val currentBmp = snapshot.currentBitmap ?: run {
            _toastMessages.tryEmit("Carga primero una imagen para editar.")
            return
        }
        val instruction = snapshot.instructionInput.trim()
        if (instruction.isEmpty()) {
            _toastMessages.tryEmit("Escribe qué cambio quieres aplicar en la imagen.")
            return
        }

        viewModelScope.launch {
            val hadSelection = snapshot.brushStrokes.isNotEmpty()
            val guideBitmap = if (hadSelection) {
                ImageMediaHelper.createSelectionGuideBitmap(currentBmp, snapshot.brushStrokes)
            } else {
                null
            }
            val recentInstructions = snapshot.versionStack
                .take(snapshot.currentVersionIndex + 1)
                .drop(1)
                .map { it.instruction }

            _editState.update {
                it.copy(
                    operationState = EditOperationState.Loading,
                    isCompareMode = false
                )
            }

            try {
                val editedBitmap = aiRepository.editImage(
                    currentBitmap = currentBmp,
                    selectionGuideBitmap = guideBitmap,
                    instruction = instruction,
                    recentHistory = recentInstructions,
                    useProModel = snapshot.useProModel
                )
                guideBitmap?.recycle()

                val newVersion = EditVersion(
                    id = UUID.randomUUID().toString(),
                    bitmap = editedBitmap,
                    instruction = instruction
                )
                _sessionGenerations.update { it + 1 }

                _editState.update { state ->
                    val truncatedStack = state.versionStack.take(state.currentVersionIndex + 1) + newVersion
                    val newIndex = truncatedStack.lastIndex
                    val newTurns = state.chatHistory + listOf(
                        EditChatTurn(
                            id = UUID.randomUUID().toString(),
                            isUser = true,
                            text = instruction,
                            hadSelectionMask = hadSelection
                        ),
                        EditChatTurn(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = "Versión v${newIndex + 1} aplicada correctamente."
                        )
                    )
                    state.copy(
                        versionStack = truncatedStack,
                        currentVersionIndex = newIndex,
                        chatHistory = newTurns,
                        instructionInput = "",
                        brushStrokes = emptyList(),
                        isBrushMode = false,
                        operationState = EditOperationState.Idle
                    )
                }
            } catch (e: CancellationException) {
                guideBitmap?.recycle()
                throw e
            } catch (e: Exception) {
                guideBitmap?.recycle()
                val err = aiRepository.mapErrorToSpanish(e)
                _editState.update {
                    it.copy(
                        operationState = EditOperationState.Error(
                            message = err.message,
                            isSafetyBlocked = err.isSafetyBlocked
                        )
                    )
                }
            }
        }
    }

    fun dismissEditError() {
        _editState.update { it.copy(operationState = EditOperationState.Idle) }
    }

    // --- ACCIONES COMPARTIDAS (DESCARGAR / GALERÍA SESIÓN / ENVIAR A VIDEO) ---

    fun downloadBitmap(context: Context, bitmap: Bitmap) {
        viewModelScope.launch {
            val saved = ImageMediaHelper.saveBitmapToDeviceGallery(context, bitmap)
            _toastMessages.tryEmit(
                if (saved) "Imagen guardada en Descargas / Imágenes."
                else "No se pudo guardar la imagen en el dispositivo."
            )
        }
    }

    fun saveToSessionGallery(bitmap: Bitmap, prompt: String, sourceLabel: String) {
        val item = SessionSavedCreation(
            id = UUID.randomUUID().toString(),
            bitmap = bitmap,
            prompt = prompt,
            sourceLabel = sourceLabel
        )
        _sessionSavedCreations.update { listOf(item) + it }
        _toastMessages.tryEmit("Guardado en sesión (se integrará a la Galería persistente en Fase 2).")
    }

    fun sendBitmapToVideo(bitmap: Bitmap) {
        _pendingVideoSeedBitmap.value = bitmap
        _toastMessages.tryEmit("Imagen preparada como fotograma inicial para Crear video (Fase 3).")
    }

    companion object {
        fun provideFactory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { LumivoStudioViewModel() }
        }
    }
}
