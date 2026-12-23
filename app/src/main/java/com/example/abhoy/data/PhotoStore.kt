package com.example.abhoy.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/** [maxSize] is the longest side in pixels. Documents stay large enough to read. */
enum class Photo(val fileName: String, val maxSize: Int) {
    Profile("photo_profile", 512),
    Nid("photo_nid", 2000),
    License("photo_license", 2000),
}

class PhotoStore(private val context: Context, private val vault: Vault) {

    fun exists(photo: Photo) = vault.exists(photo.fileName)

    suspend fun load(photo: Photo): Bitmap? = withContext(Dispatchers.IO) {
        vault.read(photo.fileName)?.let {
            BitmapFactory.decodeByteArray(it, 0, it.size) ?: throw IOException("Unreadable photo")
        }
    }

    /** Stores a smaller copy, which also drops location and other photo metadata. */
    suspend fun save(photo: Photo, source: Uri) = withContext(Dispatchers.IO) {
        val bitmap = decode(source, photo.maxSize)
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        vault.write(photo.fileName, bytes.toByteArray())
    }

    suspend fun delete(photo: Photo) = withContext(Dispatchers.IO) { vault.delete(photo.fileName) }

    private fun decode(source: Uri, maxSize: Int): Bitmap {
        val bytes = context.contentResolver.openInputStream(source)?.use { it.readBytes() }
            ?: throw IOException("Could not open photo")

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight) / (options.inSampleSize * 2) >= maxSize) {
            options.inSampleSize *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IOException("Unsupported photo")

        val ratio = maxSize.toFloat() / maxOf(decoded.width, decoded.height)
        val scaled = if (ratio < 1f) {
            decoded.scale(
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1)
            )
        } else {
            decoded
        }
        val turn = Matrix().apply { postRotate(rotation(bytes)) }
        return Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, turn, true)
    }

    private fun rotation(bytes: ByteArray): Float {
        val orientation = try {
            ExifInterface(bytes.inputStream())
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: IOException) {
            // Formats without EXIF data need no rotation.
            ExifInterface.ORIENTATION_NORMAL
        }
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }
}
