package com.lakubekas.app.core.network

import com.lakubekas.app.core.session.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/** Header penanda endpoint publik (login, register, refresh) yang tidak perlu token. */
const val NO_AUTH_HEADER_NAME = "No-Authentication"
const val NO_AUTH_HEADER = "$NO_AUTH_HEADER_NAME: true"

/**
 * Menyisipkan `Authorization: Bearer <access token>` ke setiap request (REQ-AUTH-07).
 * Berjalan di thread OkHttp (bukan main thread), sehingga runBlocking aman dipakai di sini.
 */
class AuthInterceptor(private val sessionManager: SessionManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        if (original.header(NO_AUTH_HEADER_NAME) != null) {
            return chain.proceed(original.newBuilder().removeHeader(NO_AUTH_HEADER_NAME).build())
        }

        val accessToken = runBlocking { sessionManager.current()?.accessToken }
        val request = if (accessToken != null) {
            original.newBuilder().header("Authorization", "Bearer $accessToken").build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}
