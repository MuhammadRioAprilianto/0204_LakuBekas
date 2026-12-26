package com.lakubekas.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.di.container
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Peran yang menentukan menu dan hak akses (SRS 2.3, REQ-ROLE-01). */
enum class AppMode { Guest, Member, Admin }

/** ViewModel tingkat aplikasi: menyediakan peran aktif dan kejadian "sesi berakhir". */
class AppViewModel(sessionManager: SessionManager) : ViewModel() {

    /** Peran aktif; null selama sesi belum selesai dibaca dari DataStore. */
    val mode: StateFlow<AppMode?> = sessionManager.session
        .map { session ->
            when {
                session == null -> AppMode.Guest
                session.user.isAdmin -> AppMode.Admin
                else -> AppMode.Member
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sessionExpired: SharedFlow<Unit> = sessionManager.sessionExpired

    companion object {
        val Factory = viewModelFactory {
            initializer { AppViewModel(container().sessionManager) }
        }
    }
}
