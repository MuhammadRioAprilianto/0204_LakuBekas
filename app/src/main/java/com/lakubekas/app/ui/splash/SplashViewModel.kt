package com.lakubekas.app.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.data.repository.SessionCheck
import com.lakubekas.app.di.container
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class SplashDestination { Onboarding, Login, MemberHome, AdminHome }

/**
 * Menentukan layar pertama (SRS 3.1, stimulus 1):
 * onboarding belum dilihat -> Onboarding; sesi valid -> Beranda sesuai peran; selain itu -> Login.
 */
class SplashViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            val next = if (!sessionManager.onboardingDone.first()) {
                SplashDestination.Onboarding
            } else {
                when (val check = authRepository.checkStoredSession()) {
                    SessionCheck.NoSession -> SplashDestination.Login
                    is SessionCheck.Valid -> if (check.user.isAdmin) SplashDestination.AdminHome else SplashDestination.MemberHome
                    is SessionCheck.Offline -> if (check.user.isAdmin) SplashDestination.AdminHome else SplashDestination.MemberHome
                }
            }
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < MIN_SPLASH_MS) delay(MIN_SPLASH_MS - elapsed)
            _destination.value = next
        }
    }

    companion object {
        private const val MIN_SPLASH_MS = 800L

        val Factory = viewModelFactory {
            initializer {
                val appContainer = container()
                SplashViewModel(appContainer.authRepository, appContainer.sessionManager)
            }
        }
    }
}
