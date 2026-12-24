package com.lakubekas.app.core.file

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
import java.io.IOException
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Kompresi foto sebelum diunggah (REQ-PRD-02, REQ-PRF-02, NFR-PERF-03):
 * sisi terpanjang maksimal 1080 px dan ukuran file maksimal 1 MB, orientasi EXIF dirapikan.
 * Berjalan di Dispatchers.IO (REQ-FILE-08).
 */
object ImageCompressor {

    private const val MAX_SIDE = 1080
    private const val MAX_BYTES = 1_000_000L

    /** Hasil berupa file JPG sementara di cacheDir/upload/. */
    suspend fun compress(context: Context, uri: Uri, targetDir: File = File(context.cacheDir, "upload")): File =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            // Dengan inJustDecodeBounds = true, decodeStream SELALU mengembalikan null (hanya mengisi
            // outWidth/outHeight), jadi hasilnya tidak boleh dipakai sebagai tanda gagal baca.
            val stream = resolver.openInputStream(uri) ?: throw IOException("Gambar tidak dapat dibaca")
            stream.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Format gambar tidak didukung")

            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: throw IOException("Gambar tidak dapat dibaca")

            val orientation = runCatching { resolver.openInputStream(uri)?.use { exifOrientation(it) } }.getOrNull()
                ?: ExifInterface.ORIENTATION_NORMAL
            val bitmap = flattenOnWhite(applyOrientation(scaleDown(decoded), orientation))

            targetDir.mkdirs()
            val out = File(targetDir, "${UUID.randomUUID()}.jpg")
            var quality = 90
            do {
                FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }
                quality -= 10
            } while (out.length() > MAX_BYTES && quality >= 40)
            bitmap.recycle()
            out
        }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= MAX_SIDE) return bitmap
        val ratio = MAX_SIDE.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).roundToInt(),
            (bitmap.height * ratio).roundToInt(),
            true,
        )
        if (scaled != bitmap) bitmap.recycle()
        return scaled
    }

    /** Rotasi dan pencerminan sesuai EXIF; mencakup semua 8 nilai orientasi. */
    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(-90f)
            else -> return bitmap
        }
        val result = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (result != bitmap) bitmap.recycle()
        return result
    }

    /** JPEG tidak mendukung transparansi; bagian transparan (mis. PNG) diberi latar putih, bukan hitam. */
    private fun flattenOnWhite(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap
        val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        Canvas(flat).apply {
            drawColor(Color.WHITE)
            drawBitmap(bitmap, 0f, 0f, null)
        }
        bitmap.recycle()
        return flat
    }

    private fun exifOrientation(stream: java.io.InputStream): Int =
        ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
}
