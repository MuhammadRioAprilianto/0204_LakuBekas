package com.lakubekas.app.data.repository

import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.apiCall
import com.lakubekas.app.core.network.apiCallNoData
import com.lakubekas.app.core.network.map
import com.lakubekas.app.core.session.Session
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.data.model.LoginRequest
import com.lakubekas.app.data.model.RefreshRequest
import com.lakubekas.app.data.model.RegisterRequest
import com.lakubekas.app.data.model.User
import com.lakubekas.app.data.remote.AuthApi
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

/** Hasil pemeriksaan sesi saat aplikasi dibuka (Splash). */
sealed interface SessionCheck {
    data object NoSession : SessionCheck
    data class Valid(val user: User) : SessionCheck

    /** Server tidak bisa dihubungi; pakai data pengguna terakhir yang tersimpan. */
    data class Offline(val user: User) : SessionCheck
}

/** Sumber data autentikasi: menghubungkan API auth dengan penyimpanan sesi lokal. */
class AuthRepository(
    private val api: AuthApi,
    private val sessionManager: SessionManager,
    private val json: Json,
) {
    val session: Flow<Session?> = sessionManager.session

    suspend fun login(email: String, password: String): ApiResult<User> {
        val result = apiCall(json) { api.login(LoginRequest(email.trim().lowercase(), password)) }
        if (result is ApiResult.Success) {
            sessionManager.save(result.data.accessToken, result.data.refreshToken, result.data.user)
        }
        return result.map { it.user }
    }

    suspend fun register(name: String, email: String, phone: String, password: String): ApiResult<User> =
        apiCall(json) {
            api.register(RegisterRequest(name.trim(), email.trim().lowercase(), phone.trim(), password))
        }.map { it.user }

    /**
     * Memeriksa sesi tersimpan dengan memanggil /auth/me.
     * Bila access token kedaluwarsa, [com.lakubekas.app.core.network.TokenAuthenticator]
     * otomatis memperbaruinya memakai refresh token.
     */
    suspend fun checkStoredSession(): SessionCheck {
        val stored = sessionManager.current() ?: return SessionCheck.NoSession
        return when (val result = apiCall(json) { api.me() }) {
            is ApiResult.Success -> {
                sessionManager.updateUser(result.data.user)
                SessionCheck.Valid(result.data.user)
            }
            is ApiResult.Error -> when (result.code) {
                401, 403 -> {
                    sessionManager.clear()
                    SessionCheck.NoSession
                }
                else -> SessionCheck.Offline(stored.user)
            }
        }
    }

    /** Mencabut refresh token di server lalu menghapus sesi lokal (REQ-AUTH-10). */
    suspend fun logout() {
        val refreshToken = sessionManager.current()?.refreshToken
        if (refreshToken != null) {
            apiCallNoData(json) { api.logout(RefreshRequest(refreshToken)) }
        }
        sessionManager.clear()
    }
}
