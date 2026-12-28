package com.lakubekas.app.ui.profile

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.data.model.PublicProfile
import com.lakubekas.app.data.model.User
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.data.repository.NotificationRepository
import com.lakubekas.app.data.repository.UserRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    val stats: PublicProfile? = null,
    val unreadCount: Int = 0,
    val isLoggingOut: Boolean = false,
)

/** Menu Profil (SRS 3.3): data akun, rating sebagai penjual, jumlah terjual, menu akun, logout (REQ-AUTH-10). */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val notificationRepository: NotificationRepository,
) : BaseViewModel() {

    private val loggingOut = MutableStateFlow(false)
    private val stats = MutableStateFlow<PublicProfile?>(null)
    private val unread = MutableStateFlow(0)

    val uiState: StateFlow<ProfileUiState> = combine(authRepository.session, stats, unread, loggingOut) { session, s, u, busy ->
        ProfileUiState(user = session?.user, stats = s, unreadCount = u, isLoggingOut = busy)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    private val _loggedOut = Channel<Unit>(Channel.BUFFERED)
    val loggedOut: Flow<Unit> = _loggedOut.receiveAsFlow()

    /** Statistik dan badge notifikasi diperbarui setiap layar tampil. */
    fun onResume() {
        viewModelScope.launch {
            val user = authRepository.session.first()?.user ?: return@launch
            if (!user.isAdmin) {
                val result = userRepository.publicProfile(user.id)
                if (result is ApiResult.Success) stats.value = result.data
            }
            val count = notificationRepository.unreadCount()
            if (count is ApiResult.Success) unread.value = count.data
        }
    }

    fun logout() {
        if (loggingOut.value) return
        loggingOut.value = true
        viewModelScope.launch {
            authRepository.logout()
            loggingOut.value = false
            _loggedOut.send(Unit)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                ProfileViewModel(c.authRepository, c.userRepository, c.notificationRepository)
            }
        }
    }
}
