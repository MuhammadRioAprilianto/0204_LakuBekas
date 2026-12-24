package com.lakubekas.app.core.network

import com.lakubekas.app.core.util.UiText

/** Hasil pemanggilan API (atau operasi file lokal) yang sudah diterjemahkan untuk ViewModel. */
sealed interface ApiResult<out T> {

    data class Success<T>(val data: T, val message: String = "") : ApiResult<T>

    /**
     * @param code kode HTTP (null bila gagal terhubung atau operasi lokal)
     * @param fieldErrors error per field dari server, misalnya `email -> "Email sudah terdaftar."`
     */
    data class Error(
        val message: UiText,
        val code: Int? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
    ) : ApiResult<Nothing>
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data), message)
    is ApiResult.Error -> this
}

/** Pesan sukses dari server sebagai [UiText], atau [fallback] bila kosong. */
fun ApiResult.Success<*>.messageOr(fallback: UiText): UiText =
    if (message.isNotBlank()) UiText.Raw(message) else fallback
