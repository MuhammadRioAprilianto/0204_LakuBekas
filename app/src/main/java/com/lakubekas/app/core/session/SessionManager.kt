package com.lakubekas.app.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lakubekas.app.data.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException

/** DataStore Preferences — penyimpanan key-value, BUKAN database (pedoman D.8: Room dilarang). */
private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "lakubekas_session")

/** Sesi login yang tersimpan di perangkat. */
data class Session(
    val accessToken: String,
    val refreshToken: String,
    val user: User,
)

/**
 * Menyimpan dan membaca sesi (access token, refresh token, data pengguna) secara terenkripsi.
 * Juga menjadi sumber kejadian "sesi berakhir" yang diamati oleh navigasi utama.
 */
class SessionManager(
    context: Context,
    private val json: Json,
    private val cipher: TokenCipher = TokenCipher(),
) {
    private val store = context.sessionDataStore

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Dipancarkan saat refresh token ditolak server (REQ-AUTH-08). */
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    private val preferences: Flow<Preferences> = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    /** Sesi saat ini; null berarti belum login (Guest). */
    val session: Flow<Session?> = preferences
        .map { prefs -> decode(prefs) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    val onboardingDone: Flow<Boolean> = preferences.map { it[KEY_ONBOARDING_DONE] ?: false }

    suspend fun current(): Session? = session.first()

    suspend fun save(accessToken: String, refreshToken: String, user: User) {
        store.edit { prefs ->
            prefs[KEY_ACCESS] = cipher.encrypt(accessToken)
            prefs[KEY_REFRESH] = cipher.encrypt(refreshToken)
            prefs[KEY_USER] = cipher.encrypt(json.encodeToString(User.serializer(), user))
        }
    }

    suspend fun updateUser(user: User) {
        store.edit { prefs -> prefs[KEY_USER] = cipher.encrypt(json.encodeToString(User.serializer(), user)) }
    }

    suspend fun clear() {
        store.edit { prefs ->
            prefs.remove(KEY_ACCESS)
            prefs.remove(KEY_REFRESH)
            prefs.remove(KEY_USER)
        }
    }

    fun notifySessionExpired() {
        _sessionExpired.tryEmit(Unit)
    }

    suspend fun setOnboardingDone() {
        store.edit { prefs -> prefs[KEY_ONBOARDING_DONE] = true }
    }

    /** Ketentuan barang terlarang sudah ditampilkan saat pertama memasang iklan (SRS 6.5). */
    val prohibitedNoticeSeen: Flow<Boolean> = preferences.map { it[KEY_PROHIBITED_SEEN] ?: false }

    suspend fun setProhibitedNoticeSeen() {
        store.edit { prefs -> prefs[KEY_PROHIBITED_SEEN] = true }
    }

    /** Tips Transaksi Aman sudah ditampilkan saat checkout pertama (NFR-SAFE-01). */
    val safetyTipsSeen: Flow<Boolean> = preferences.map { it[KEY_SAFETY_SEEN] ?: false }

    suspend fun setSafetyTipsSeen() {
        store.edit { prefs -> prefs[KEY_SAFETY_SEEN] = true }
    }

    private fun decode(prefs: Preferences): Session? {
        val access = prefs[KEY_ACCESS]?.let(cipher::decrypt) ?: return null
        val refresh = prefs[KEY_REFRESH]?.let(cipher::decrypt) ?: return null
        val userJson = prefs[KEY_USER]?.let(cipher::decrypt) ?: return null
        val user = runCatching { json.decodeFromString(User.serializer(), userJson) }.getOrNull() ?: return null
        return Session(access, refresh, user)
    }

    private companion object {
        val KEY_ACCESS = stringPreferencesKey("access_token")
        val KEY_REFRESH = stringPreferencesKey("refresh_token")
        val KEY_USER = stringPreferencesKey("user")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val KEY_PROHIBITED_SEEN = booleanPreferencesKey("prohibited_notice_seen")
        val KEY_SAFETY_SEEN = booleanPreferencesKey("safety_tips_seen")
    }
}
