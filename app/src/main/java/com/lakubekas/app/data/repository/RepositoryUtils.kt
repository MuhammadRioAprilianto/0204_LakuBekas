package com.lakubekas.app.data.repository

import android.content.Context
import android.net.Uri
import com.lakubekas.app.R
import com.lakubekas.app.core.file.ImageCompressor
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.UiText
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException

/** Ukuran halaman default (SRS 4.4: limit default 20). */
const val PAGE_SIZE = 20

private val TEXT = "text/plain".toMediaType()
private val JPEG = "image/jpeg".toMediaType()

/** Menyusun query map tanpa nilai kosong. */
fun queryOf(vararg pairs: Pair<String, Any?>): Map<String, String> =
    pairs.mapNotNull { (key, value) ->
        val text = value?.toString()?.trim()
        if (text.isNullOrEmpty()) null else key to text
    }.toMap()

fun String.toTextBody(): RequestBody = toRequestBody(TEXT)

fun File.toImagePart(field: String): MultipartBody.Part =
    MultipartBody.Part.createFormData(field, name, asRequestBody(JPEG))

/**
 * Mengompresi foto lalu menjalankan [block] dengan file hasil kompresi.
 * File sementara selalu dihapus setelah selesai. Gagal membaca gambar menjadi [ApiResult.Error].
 */
suspend fun <T> withCompressedImages(
    context: Context,
    uris: List<Uri>,
    block: suspend (List<File>) -> ApiResult<T>,
): ApiResult<T> {
    val files = mutableListOf<File>()
    return try {
        uris.forEach { files += ImageCompressor.compress(context, it) }
        block(files)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ApiResult.Error(UiText.Res(R.string.error_image_read))
    } catch (e: SecurityException) {
        ApiResult.Error(UiText.Res(R.string.error_image_read))
    } finally {
        files.forEach { it.delete() }
    }
}
