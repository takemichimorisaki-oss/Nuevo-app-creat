package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.BrushStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object ImageMediaHelper {

    /**
     * Decodifica un Uri del Photo Picker escalándolo para mantener las 14 referencias bajo 20 MB totales.
     */
    suspend fun loadScaledBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1024
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val origWidth = boundsOptions.outWidth
            val origHeight = boundsOptions.outHeight
            if (origWidth <= 0 || origHeight <= 0) return@withContext null

            var sampleSize = 1
            while (origWidth / sampleSize > maxDimension * 2 || origHeight / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val maxSide = maxOf(decoded.width, decoded.height)
            if (maxSide <= maxDimension) {
                return@withContext decoded
            }
            val scale = maxDimension.toFloat() / maxSide.toFloat()
            val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            if (scaled !== decoded) decoded.recycle()
            scaled
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Genera una copia de la imagen con los trazos de selección pintados en magenta brillante
     * para indicar visualmente al modelo qué objeto o zona editar.
     */
    fun createSelectionGuideBitmap(
        baseBitmap: Bitmap,
        strokes: List<BrushStroke>
    ): Bitmap? {
        if (strokes.isEmpty()) return null
        val mutable = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val minDim = minOf(baseBitmap.width, baseBitmap.height).toFloat()

        strokes.forEach { stroke ->
            if (stroke.normalizedPoints.isEmpty()) return@forEach
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 255, 0, 212)
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (minDim * stroke.strokeWidthRatio).coerceAtLeast(8f)
            }
            if (stroke.normalizedPoints.size == 1) {
                val p = stroke.normalizedPoints.first()
                canvas.drawCircle(
                    p.x * baseBitmap.width,
                    p.y * baseBitmap.height,
                    paint.strokeWidth / 2f,
                    Paint(paint).apply { style = Paint.Style.FILL }
                )
            } else {
                val path = Path()
                stroke.normalizedPoints.forEachIndexed { idx, pt ->
                    val x = pt.x * baseBitmap.width
                    val y = pt.y * baseBitmap.height
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                canvas.drawPath(path, paint)
            }
        }
        return mutable
    }

    /**
     * Guarda una imagen generada o editada en la galería pública del dispositivo sin requerir permisos en API 29+.
     */
    suspend fun saveBitmapToDeviceGallery(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String = "Lumivo"
    ): Boolean = withContext(Dispatchers.IO) {
        val filename = "${fileNamePrefix}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Lumivo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        var imageUri: Uri? = null
        try {
            imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext false
            resolver.openOutputStream(imageUri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IOException("Fallo al comprimir PNG")
                }
            } ?: throw IOException("No se pudo abrir flujo de salida")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(imageUri, contentValues, null, null)
            }
            true
        } catch (e: Exception) {
            imageUri?.let { resolver.delete(it, null, null) }
            false
        }
    }
}
