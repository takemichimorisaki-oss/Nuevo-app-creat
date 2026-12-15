package com.example.ai

/**
 * Constantes centralizadas de modelos de Lumivo.
 * Modifica estos identificadores aquí para actualizar los motores en toda la app.
 */
object ModelConfig {
    // Generación y edición de imágenes (Nano Banana)
    const val IMAGE_MODEL_ID = "gemini-nano-banana-2.1"
    const val IMAGE_PRO_MODEL_ID = "gemini-3-pro-image"

    // Planificación, guion cinematográfico, ficha de estilo y mejora de prompts
    const val TEXT_PRIMARY_MODEL_ID = "gemini-4-hydrogen"
    const val TEXT_FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"

    // Video (Fases 3 y 4): reemplazo oficial tras el cierre de los previews de Veo 3.1 en octubre 2026
    const val VIDEO_MODEL_ID = "gemini-omni-1.2-flash"
    const val VIDEO_MAX_CLIP_SECONDS = 15

    // Límites de carga y tiempos de espera
    const val MAX_REFERENCE_IMAGES = 14
    const val MAX_VARIANTS = 4
    const val TEXT_PRIMARY_TIMEOUT_MS = 25_000L
    const val TEXT_FALLBACK_TIMEOUT_MS = 35_000L
    const val IMAGE_TIMEOUT_MS = 60_000L

    // Enlace externo a Google Flow para edición avanzada
    const val GOOGLE_FLOW_URL = "https://flow.google.com"
}

/**
 * Detección de capacidades expuestas por el modelo activo en tiempo de ejecución.
 * Si una capacidad no está soportada por el backend actual, la UI la desactiva con aviso claro.
 */
data class ModelCapabilities(
    val activeImageModelId: String = ModelConfig.IMAGE_MODEL_ID,
    val supportsTransparentBackground: Boolean = false,
    val supportsSvgOutput: Boolean = false,
    val supportsBrushSelectionEdit: Boolean = true,
    val supportsReferenceImages: Boolean = true,
    val maxReferenceImages: Int = ModelConfig.MAX_REFERENCE_IMAGES,
    val supportsSceneExtension: Boolean = true
)
