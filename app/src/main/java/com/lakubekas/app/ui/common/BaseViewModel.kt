package com.lakubekas.app.ui.common

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.asString
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Kelas dasar ViewModel: menyediakan saluran [events] untuk kejadian satu kali
 * (Snackbar, kembali setelah menyimpan, membuka halaman lain).
 */
abstract class BaseViewModel : ViewModel() {

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    protected fun send(event: UiEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    protected fun showMessage(text: UiText) = send(UiEvent.ShowMessage(text))
}

/**
 * Mengamati [UiEvent] dari ViewModel di layar.
 * @param onNavigate menangani event navigasi (OpenProduct, OpenOffer, OpenTransaction)
 */
@Composable
fun CollectEvents(
    events: Flow<UiEvent>,
    onShowMessage: (String) -> Unit,
    onFinish: () -> Unit = {},
    onNavigate: (UiEvent) -> Unit = {},
) {
    val context: Context = LocalContext.current
    val showMessage by rememberUpdatedState(onShowMessage)
    val finish by rememberUpdatedState(onFinish)
    val navigate by rememberUpdatedState(onNavigate)
    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> showMessage(event.text.asString(context))
                is UiEvent.Finish -> {
                    event.message?.let { showMessage(it.asString(context)) }
                    finish()
                }
                else -> navigate(event)
            }
        }
    }
}
