package com.lakubekas.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.di.container
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** REQ-AUTH-12: menyimpan penanda bahwa onboarding sudah dilihat. */
class OnboardingViewModel(private val sessionManager: SessionManager) : ViewModel() {

    private val _finished = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    fun finish() {
        viewModelScope.launch {
            sessionManager.setOnboardingDone()
            _finished.value = true
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { OnboardingViewModel(container().sessionManager) }
        }
    }
}
