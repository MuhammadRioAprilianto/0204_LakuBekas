package com.lakubekas.app.data.repository

import android.content.Context
import android.net.Uri
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.apiCall
import com.lakubekas.app.core.network.map
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.data.model.ProfileRequest
import com.lakubekas.app.data.model.PublicProfile
import com.lakubekas.app.data.model.User
import com.lakubekas.app.data.remote.UserApi
import kotlinx.serialization.json.Json

/** Profil pengguna yang login dan profil publik penjual (SRS 3.3). */
class UserRepository(
    private val api: UserApi,
    private val sessionManager: SessionManager,
    private val context: Context,
    private val json: Json,
) {
    /** REQ-PRF-01. Data sesi lokal ikut diperbarui agar nama di Beranda/Profil langsung berubah. */
    suspend fun updateProfile(name: String, phone: String, city: String, bio: String): ApiResult<User> {
        val result = apiCall(json) { api.updateMe(ProfileRequest(name.trim(), phone.trim(), city.trim(), bio.trim())) }
        if (result is ApiResult.Success) sessionManager.updateUser(result.data.user)
        return result.map { it.user }
    }

    /** REQ-PRF-02: avatar dikompresi maksimal 1 MB sebelum diunggah. */
    suspend fun uploadAvatar(uri: Uri): ApiResult<User> {
        val result = withCompressedImages(context, listOf(uri)) { files ->
            apiCall(json) { api.uploadAvatar(files.first().toImagePart("avatar")) }
        }
        if (result is ApiResult.Success) sessionManager.updateUser(result.data.user)
        return result.map { it.user }
    }

    /** REQ-PRF-08 */
    suspend fun publicProfile(id: Int): ApiResult<PublicProfile> = apiCall(json) { api.publicProfile(id) }
}
