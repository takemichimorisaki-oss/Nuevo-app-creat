package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AspectRatioOption
import com.example.model.CameraLightPreset
import com.example.model.ContentTypePreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseAiRepository"

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)
private val SAFETY_PHRASES = listOf(
    "safety",
    "blocked",
    "policy",
    "prohibited",
    "harm"
)

data class AiErrorInfo(
    val message: String,
    val isSafetyBlocked: Boolean = false
)

/**
 * Repositorio central de Lumivo sobre Firebase AI Logic (sin API key en cliente).
 * Gestiona texto (mejora de prompts / ideas aleatorias) e imágenes (generación y edición multi-turno).
 */
class FirebaseAiRepository {

    val capabilities = ModelCapabilities(
        activeImageModelId = ModelConfig.IMAGE_MODEL_ID,
        supportsTransparentBackground = false,
        supportsSvgOutput = false,
        supportsBrushSelectionEdit = true,
        supportsReferenceImages = true,
        maxReferenceImages = ModelConfig.MAX_REFERENCE_IMAGES,
        supportsSceneExtension = true
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        // gemini-4-hydrogen requiere ThinkingLevel.LOW (MINIMAL lanza HTTP 400)
        createTextModel(ModelConfig.TEXT_PRIMARY_MODEL_ID, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(ModelConfig.TEXT_FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL)
    }

    private fun createImageModel(
        aspectRatio: AspectRatioOption?,
        useProModel: Boolean = false
    ): GenerativeModel {
        val modelId = if (useProModel) ModelConfig.IMAGE_PRO_MODEL_ID else ModelConfig.IMAGE_MODEL_ID
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            if (aspectRatio != null) {
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio.sdkAspectRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        }
        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = config
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runTextWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(ModelConfig.TEXT_PRIMARY_TIMEOUT_MS) { block(primaryTextModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Modelo primario agotó tiempo; cambiando a fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Error transitorio en modelo primario; cambiando a fallback", e)
        }
        return withTimeout(ModelConfig.TEXT_FALLBACK_TIMEOUT_MS) { block(fallbackTextModel) }
    }

    /**
     * Convierte una idea breve del usuario en un prompt visual rico y detallado en español.
     */
    suspend fun enhancePrompt(
        shortIdea: String,
        contentType: ContentTypePreset,
        cameraLight: CameraLightPreset
    ): String {
        val instruction = buildString {
            appendLine("Eres director de arte experto en prompts de generación de imágenes.")
            appendLine("Convierte la siguiente idea corta en un único prompt visual detallado, vívido y concreto en español (máximo 85 palabras).")
            appendLine("No incluyas explicaciones, comillas, encabezados ni listas; responde únicamente con el prompt mejorado.")
            appendLine("Estilo objetivo: ${contentType.label} (${contentType.promptDirective}).")
            if (cameraLight != CameraLightPreset.SIN_PREFERENCIA) {
                appendLine("Cámara e iluminación: ${cameraLight.label} (${cameraLight.promptDirective}).")
            }
            appendLine("Idea del usuario: $shortIdea")
        }
        val text = runTextWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(instruction).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString().trim()
        }
        if (text.isBlank()) {
            throw IllegalStateException("El modelo devolvió un prompt vacío.")
        }
        return text
    }

    /**
     * Genera una idea creativa aleatoria lista para usar como prompt.
     */
    suspend fun generateSurprisePrompt(contentType: ContentTypePreset): String {
        val instruction = buildString {
            appendLine("Genera una única idea creativa, original y visualmente impactante en español para crear una imagen.")
            appendLine("Adapta la escena al estilo '${contentType.label}'.")
            appendLine("Máximo 55 palabras, con sujeto claro, entorno, ambiente e iluminación. Responde solo con el prompt sin comillas ni prefijos.")
        }
        val text = runTextWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(instruction).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString().trim()
        }
        if (text.isBlank()) {
            throw IllegalStateException("No se pudo generar una idea aleatoria.")
        }
        return text
    }

    /**
     * Construye el prompt final combinando texto del usuario, preset de contenido y cámara/iluminación.
     */
    fun composeGenerationPrompt(
        userPrompt: String,
        contentType: ContentTypePreset,
        cameraLight: CameraLightPreset,
        referenceCount: Int,
        variantIndex: Int,
        totalVariants: Int
    ): String {
        return buildString {
            append(userPrompt.trim())
            append(". Estilo visual: ")
            append(contentType.promptDirective)
            if (cameraLight != CameraLightPreset.SIN_PREFERENCIA) {
                append(". ")
                append(cameraLight.promptDirective)
            }
            if (referenceCount > 0) {
                append(". Mantén coherencia visual de personaje, producto o estilo usando las $referenceCount imágenes de referencia adjuntas.")
            }
            if (totalVariants > 1) {
                append(" (Propuesta creativa #${variantIndex + 1} con ligera variación de encuadre o composición.)")
            }
        }
    }

    /**
     * Genera una variante de imagen con Nano Banana 2.1 (y referencias opcionales).
     */
    suspend fun generateImageVariant(
        finalPrompt: String,
        aspectRatio: AspectRatioOption,
        referenceBitmaps: List<Bitmap>,
        useProModel: Boolean = false
    ): Bitmap {
        val model = createImageModel(aspectRatio = aspectRatio, useProModel = useProModel)
        val payload: Content = content {
            referenceBitmaps.take(ModelConfig.MAX_REFERENCE_IMAGES).forEach { bitmap ->
                image(bitmap)
            }
            text(finalPrompt)
        }
        val response = withTimeout(ModelConfig.IMAGE_TIMEOUT_MS) {
            model.generateContent(payload)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("El modelo no devolvió ninguna imagen en la respuesta.")
    }

    /**
     * Aplica una edición multi-turno sobre la última versión de la imagen.
     * Si el usuario pintó una selección sobre el lienzo, se adjunta también la guía visual marcada.
     */
    suspend fun editImage(
        currentBitmap: Bitmap,
        selectionGuideBitmap: Bitmap?,
        instruction: String,
        recentHistory: List<String>,
        useProModel: Boolean = false
    ): Bitmap {
        val model = createImageModel(aspectRatio = null, useProModel = useProModel)
        val fullInstruction = buildString {
            appendLine("Edita la imagen principal siguiendo con precisión la instrucción del usuario.")
            appendLine("Conserva intactos todos los elementos, iluminación, proporciones y detalles que no se pidió cambiar.")
            if (recentHistory.isNotEmpty()) {
                appendLine("Ediciones previas aplicadas en esta sesión: ${recentHistory.takeLast(4).joinToString(" -> ")}.")
            }
            if (selectionGuideBitmap != null) {
                appendLine("Se adjunta una segunda imagen guía donde la zona marcada con trazos brillantes magenta/cian indica el área exacta seleccionada por el usuario para editar.")
                appendLine("Aplica el cambio principalmente dentro de esa zona marcada y no muestres los trazos de marcador en el resultado final.")
            }
            appendLine("Instrucción de edición: ${instruction.trim()}")
        }
        val payload: Content = content {
            image(currentBitmap)
            if (selectionGuideBitmap != null) {
                image(selectionGuideBitmap)
            }
            text(fullInstruction)
        }
        val response = withTimeout(ModelConfig.IMAGE_TIMEOUT_MS) {
            model.generateContent(payload)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("El modelo no devolvió una imagen editada.")
    }

    /**
     * Traduce errores técnicos de Firebase AI / red a mensajes claros y amables en español.
     */
    fun mapErrorToSpanish(e: Throwable): AiErrorInfo {
        Log.e(TAG, "Error en operación de Firebase AI", e)
        val rawMessage = e.message.orEmpty().lowercase()

        if (e is PromptBlockedException || e is ResponseStoppedException ||
            SAFETY_PHRASES.any { it in rawMessage }
        ) {
            return AiErrorInfo(
                message = "La solicitud fue bloqueada por las políticas de seguridad de contenido. " +
                    "Por favor, reformula tu prompt con una descripción alternativa y más neutra.",
                isSafetyBlocked = true
            )
        }

        if (e is TimeoutCancellationException || e is RequestTimeoutException) {
            return AiErrorInfo(
                message = "La generación superó el tiempo límite (60 s). Inténtalo de nuevo o reduce el número de referencias."
            )
        }

        if (e is QuotaExceededException || "429" in rawMessage || "quota" in rawMessage || "resource_exhausted" in rawMessage) {
            return AiErrorInfo(
                message = "Se alcanzó el límite de cuota o solicitudes por minuto. " +
                    "Verifica que tu proyecto Firebase esté en el plan Blaze de pago o espera unos segundos."
            )
        }

        if ("403" in rawMessage || "app check" in rawMessage || "permission" in rawMessage) {
            return AiErrorInfo(
                message = "Error de verificación App Check o permisos (403). Comprueba la configuración de Firebase AI Logic en tu proyecto."
            )
        }

        if ("network" in rawMessage || "unable to resolve host" in rawMessage || "timeout" in rawMessage || "connect" in rawMessage) {
            return AiErrorInfo(
                message = "No se pudo conectar con los servidores de Gemini. Revisa tu conexión a internet."
            )
        }

        val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Error desconocido"
        return AiErrorInfo(
            message = "Ocurrió un error al procesar la solicitud: $detail"
        )
    }
}
