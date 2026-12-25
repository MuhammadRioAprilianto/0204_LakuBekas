package com.lakubekas.app.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.lakubekas.app.LakuBekasApp

/**
 * Mengambil [AppContainer] dari dalam blok `initializer { }` pada ViewModel Factory.
 *
 * Contoh:
 * ```
 * val Factory = viewModelFactory {
 *     initializer { LoginViewModel(container().authRepository, createSavedStateHandle()) }
 * }
 * ```
 */
fun CreationExtras.container(): AppContainer = (this[APPLICATION_KEY] as LakuBekasApp).container
