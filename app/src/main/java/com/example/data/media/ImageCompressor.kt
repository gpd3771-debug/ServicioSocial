package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class ImageCompressor(private val context: Context) {

    private val offlineDir: File
        get() = File(context.filesDir, "offline_evidences").apply { mkdirs() }

    /**
     * Compresses an image URI into a max-1280px JPEG (75% quality) stored in app-private storage.
     * Supports both immediate online upload and offline queuing.
     */
    suspend fun compressToLocalFile(
        uri: Uri,
        maxDimension: Int = 1280,
        quality: Int = 75
    ): File = withContext(Dispatchers.IO) {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: throw IllegalArgumentException("No se pudo leer la imagen seleccionada.")

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) {
            throw IllegalArgumentException("Archivo de imagen no válido.")
        }

        var inSampleSize = 1
        while (max(srcWidth / inSampleSize, srcHeight / inSampleSize) > maxDimension * 2) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalArgumentException("No se pudo decodificar la imagen.")

        val rotationDegrees = readExifRotation(uri)
        val rotated = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val targetW: Int
        val targetH: Int
        if (rotated.width > maxDimension || rotated.height > maxDimension) {
            if (rotated.width > rotated.height) {
                targetW = maxDimension
                targetH = ((rotated.height.toFloat() * maxDimension) / rotated.width).roundToInt().coerceAtLeast(1)
            } else {
                targetH = maxDimension
                targetW = ((rotated.width.toFloat() * maxDimension) / rotated.height).roundToInt().coerceAtLeast(1)
            }
        } else {
            targetW = rotated.width
            targetH = rotated.height
        }

        val scaled = if (targetW != rotated.width || targetH != rotated.height) {
            Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                if (it !== rotated) rotated.recycle()
            }
        } else {
            rotated
        }

        // Composite on white background to ensure clean JPEG output
        val finalBitmap = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(finalBitmap)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(scaled, 0f, 0f, null)
        scaled.recycle()

        val outFile = File(offlineDir, "ev_${UUID.randomUUID()}.jpg")
        FileOutputStream(outFile).use { fos ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
        }
        finalBitmap.recycle()

        outFile
    }

    private fun readExifRotation(uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }
}
