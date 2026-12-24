package com.lakubekas.app.core.network

import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.data.model.RefreshRequest
import com.lakubekas.app.data.remote.AuthApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Dipanggil OkHttp ketika server membalas 401 (REQ-AUTH-08):
 * 1. Bila request tidak membawa token, tidak ada yang perlu diperbarui.
 * 2. Bila request lain sudah lebih dulu memperbarui token, cukup ulangi dengan token terbaru.
 * 3. Selain itu panggil POST /auth/refresh satu kali (dijaga [Mutex]), simpan token baru,
 *    lalu ulangi request awal.
 * 4. Bila refresh ditolak (401/403), hapus sesi dan beri tahu UI agar kembali ke Login.
 */
class TokenAuthenticator(
    private val sessionManager: SessionManager,
    private val refreshApi: AuthApi,
) : Authenticator {

    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        val failedRequest = response.request
        val sentToken = failedRequest.header("Authorization")?.removePrefix("Bearer ") ?: return null
        if (response.priorResponseCount() >= 1) return null // sudah dicoba ulang sekali

        return runBlocking {
            mutex.withLock {
                val current = sessionManager.current() ?: return@withLock null

                if (current.accessToken != sentToken) {
                    return@withLock failedRequest.withToken(current.accessToken)
                }

                val refreshResponse = try {
                    refreshApi.refresh(RefreshRequest(current.refreshToken))
                } catch (e: Exception) {
                    null // gagal jaringan: sesi tidak dihapus
                }
                val payload = refreshResponse?.body()?.data

                when {
                    refreshResponse != null && refreshResponse.isSuccessful && payload != null -> {
                        sessionManager.save(payload.accessToken, payload.refreshToken, payload.user)
                        failedRequest.withToken(payload.accessToken)
                    }
                    refreshResponse != null && refreshResponse.code() in listOf(401, 403) -> {
                        sessionManager.clear()
                        sessionManager.notifySessionExpired()
                        null
                    }
                    else -> null
                }
            }
        }
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header("Authorization", "Bearer $token").build()

    private fun Response.priorResponseCount(): Int {
        var count = 0
        var prior = priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
