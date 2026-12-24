package com.lakubekas.app.core.network

import com.lakubekas.app.R
import com.lakubekas.app.core.util.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import java.io.IOException

/** Satu halaman data hasil endpoint daftar (SRS 4.4: page, limit, total). */
data class Page<T>(
    val items: List<T>,
    val page: Int,
    val limit: Int,
    val total: Int,
) {
    val endReached: Boolean get() = items.isEmpty() || page * limit >= total
}

/** Isi `data` beserta `meta` dari satu respons. */
data class EnvelopeData<T>(val data: T, val meta: PageMeta?, val message: String)

/**
 * Menjalankan request Retrofit dan mengubah hasilnya menjadi [ApiResult].
 * Dipakai untuk endpoint yang selalu mengembalikan `data`.
 */
suspend fun <T : Any> apiCall(
    json: Json,
    call: suspend () -> Response<ApiEnvelope<T>>,
): ApiResult<T> = when (val result = apiCallEnvelope(json, call)) {
    is ApiResult.Success -> ApiResult.Success(result.data.data, result.data.message)
    is ApiResult.Error -> result
}

/** Untuk endpoint daftar berpagination: `data` berupa list dan `meta` berisi page/limit/total. */
suspend fun <T : Any> apiCallPaged(
    json: Json,
    call: suspend () -> Response<ApiEnvelope<List<T>>>,
): ApiResult<Page<T>> = when (val result = apiCallEnvelope(json, call)) {
    is ApiResult.Success -> {
        val meta = result.data.meta
        val items = result.data.data
        ApiResult.Success(
            Page(
                items = items,
                page = meta?.page ?: 1,
                limit = meta?.limit ?: items.size,
                total = meta?.total ?: items.size,
            ),
            result.data.message,
        )
    }
    is ApiResult.Error -> result
}

/** Mengembalikan `data` dan `meta` sekaligus (misalnya notifikasi: daftar + jumlah belum dibaca). */
suspend fun <T : Any> apiCallEnvelope(
    json: Json,
    call: suspend () -> Response<ApiEnvelope<T>>,
): ApiResult<EnvelopeData<T>> = try {
    val response = call()
    val body = response.body()
    if (response.isSuccessful && body != null && body.success) {
        val data = body.data
        if (data != null) ApiResult.Success(EnvelopeData(data, body.meta, body.message), body.message)
        else ApiResult.Error(UiText.Res(R.string.error_parse), response.code())
    } else {
        parseError(json, response)
    }
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    ApiResult.Error(UiText.Res(R.string.error_network))
} catch (e: SerializationException) {
    ApiResult.Error(UiText.Res(R.string.error_parse))
}

/** Untuk endpoint yang tidak mengembalikan `data` (misalnya logout, hapus). */
suspend fun apiCallNoData(
    json: Json,
    call: suspend () -> Response<ApiEnvelope<JsonElement>>,
): ApiResult<Unit> = try {
    val response = call()
    val body = response.body()
    if (response.isSuccessful && body != null && body.success) {
        ApiResult.Success(Unit, body.message)
    } else {
        parseError(json, response)
    }
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    ApiResult.Error(UiText.Res(R.string.error_network))
} catch (e: SerializationException) {
    ApiResult.Error(UiText.Res(R.string.error_parse))
}

private fun parseError(json: Json, response: Response<*>): ApiResult.Error {
    val raw = try {
        response.errorBody()?.string()
    } catch (e: IOException) {
        null
    }
    val parsed = raw?.let { runCatching { json.decodeFromString(ApiErrorBody.serializer(), it) }.getOrNull() }
    val message = parsed?.message?.takeIf { it.isNotBlank() }
    return ApiResult.Error(
        message = if (message != null) UiText.Raw(message) else UiText.Res(R.string.error_generic),
        code = response.code(),
        fieldErrors = parsed?.errors.orEmpty(),
    )
}
