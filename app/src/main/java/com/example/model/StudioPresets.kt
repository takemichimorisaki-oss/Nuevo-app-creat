package com.example.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import com.google.firebase.ai.type.AspectRatio

enum class AspectRatioOption(
    val label: String,
    val sdkAspectRatio: AspectRatio,
    val ratioValue: Float
) {
    SQUARE_1_1("1:1", AspectRatio.SQUARE_1x1, 1f),
    LANDSCAPE_16_9("16:9", AspectRatio.LANDSCAPE_16x9, 16f / 9f),
    PORTRAIT_9_16("9:16", AspectRatio.PORTRAIT_9x16, 9f / 16f),
    LANDSCAPE_4_3("4:3", AspectRatio.LANDSCAPE_4x3, 4f / 3f),
    PORTRAIT_3_4("3:4", AspectRatio.PORTRAIT_3x4, 3f / 4f)
}

enum class ContentTypePreset(
    val label: String,
    val promptDirective: String
) {
    FOTORREALISTA("Fotorrealista", "fotografía ultrarrealista de alta definición, textura natural, lente real"),
    RETRATO("Retrato", "retrato editorial expresivo, enfoque nítido en los ojos, bokeh suave"),
    PRODUCTO("Producto / e-commerce", "fotografía comercial de producto de estudio, superficie limpia, iluminación profesional de e-commerce"),
    ARQUITECTURA("Arquitectura e interiores", "fotografía arquitectónica y diseño de interiores con líneas limpias y perspectiva equilibrada"),
    PAISAJE("Paisaje", "paisaje panorámico atmosférico con gran profundidad y riqueza natural"),
    ANIME("Anime / manga", "ilustración estilo anime japonés cinematográfico con sombreado cel y líneas expresivas"),
    COMIC("Cómic", "arte estilo cómic moderno con entintado dinámico, tramas y contraste dramático"),
    ILUSTRACION("Ilustración digital", "ilustración digital de alto detalle con pinceladas estilizadas y composición artística"),
    OLEO_ACUARELA("Pintura al óleo / acuarela", "pintura tradicional al óleo y acuarela con textura visible de pigmento y lienzo"),
    TRES_D_PIXAR("3D / Pixar", "render 3D estilizado de animación cinematográfica con iluminación global suave y materiales táctiles"),
    PIXEL_ART("Pixel art", "pixel art retro nítido de alta artesanía con paleta limitada y bordes definidos"),
    LOGO("Logo / branding", "diseño limpio de logotipo y branding moderno, formas icónicas simples, composición centrada"),
    POSTER("Póster con texto", "póster gráfico editorial con tipografía integrada limpia, jerarquía visual llamativa"),
    INFOGRAFIA("Infografía", "infografía visual estructurada, diagramas claros, iconografía limpia y lectura ordenada"),
    MEME("Meme", "imagen humorística estilo meme de internet, encuadre expresivo y texto legible en estilo impacto"),
    CONCEPT_ART("Concept art", "concept art profesional de personajes, criaturas y escenarios para cine o videojuegos"),
    MODA("Moda", "fotografía editorial de alta costura, estilismo vanguardista y pose dinámica"),
    COMIDA("Comida", "fotografía gastronómica apetitosa de primer plano con vapor y texturas frescas"),
    SCIFI_FANTASIA("Ciencia ficción / fantasía", "escena inmersiva de ciencia ficción y fantasía con tecnología futurista y atmósfera épica"),
    TERROR_SUAVE("Terror suave", "atmósfera inquietante de misterio y suspenso gótico suave, sombras profundas sin violencia explícita"),
    FANTASIA_EPICA("Fantasía épica", "fantasía épica grandiosa con iluminación mística, arquitectura monumental y escala heroica"),
    MINIMALISTA("Minimalista", "composición minimalista depurada con amplio espacio negativo y formas esenciales"),
    RETRO_VINTAGE("Retro / vintage", "estética retro vintage analógica con grano fílmico sutil y paleta nostálgica"),
    CYBERPUNK("Cyberpunk", "estética cyberpunk nocturna bajo lluvia con neones cian y magenta y reflejos metálicos")
}

enum class CameraLightPreset(
    val label: String,
    val promptDirective: String
) {
    SIN_PREFERENCIA("Automática", ""),
    PRIMER_PLANO("Primer plano", "encuadre en primer plano detallado, poca profundidad de campo"),
    GRAN_ANGULAR("Gran angular", "lente gran angular de 24mm con perspectiva amplia y envolvente"),
    LUZ_DORADA("Luz dorada", "iluminación cálida de hora dorada al atardecer con destellos suaves"),
    NEON("Neón", "iluminación intensa de luces de neón con reflejos de color vibrantes"),
    ESTUDIO("Luz de estudio", "iluminación controlada de estudio con softbox, clave principal y luz de relleno"),
    CONTRALUZ("Contraluz", "contraluz dramático con silueta luminosa y halo en los bordes"),
    HORA_AZUL("Hora azul", "atmósfera fría y serena de hora azul al crepúsculo"),
    CENITAL("Plano cenital", "toma cenital aérea vista directamente desde arriba"),
    ANAMORFICO("Cinematográfico", "encuadre anamórfico de cine 35mm con gradación de color fílmica")
}

data class ReferenceImageItem(
    val id: String,
    val uri: Uri,
    val bitmap: Bitmap
)

data class GeneratedImageVariant(
    val id: String,
    val index: Int,
    val bitmap: Bitmap,
    val finalPrompt: String,
    val aspectRatio: AspectRatioOption,
    val contentType: ContentTypePreset,
    val cameraLight: CameraLightPreset,
    val modelUsed: String
)

data class EditVersion(
    val id: String,
    val bitmap: Bitmap,
    val instruction: String
)

data class EditChatTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val hadSelectionMask: Boolean = false
)

data class BrushStroke(
    val normalizedPoints: List<Offset>,
    val strokeWidthRatio: Float = 0.045f
)

enum class QuickEditTemplate(
    val label: String,
    val promptTemplate: String
) {
    REMOVE_BG("Quitar fondo", "Elimina completamente el fondo dejando al sujeto principal aislado sobre un fondo liso neutro limpio."),
    CHANGE_BG("Cambiar fondo", "Cambia el fondo por un paisaje cinematográfico al atardecer manteniendo intactos al sujeto, su iluminación y proporciones."),
    TRANSLATE_SIGN("Editar / traducir letreros", "Traduce o reemplaza el texto visible de los letreros al español conservando la tipografía, perspectiva y textura original."),
    ANIME_STYLE("Convertir a anime", "Transforma toda la imagen a estilo anime japonés cinematográfico conservando exactamente la pose, composición y rasgos principales.")
}
