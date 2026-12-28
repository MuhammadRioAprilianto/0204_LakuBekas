package com.lakubekas.app.ui.offer.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.data.model.Offer
import com.lakubekas.app.data.model.OfferMessage
import com.lakubekas.app.data.repository.OfferRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.navigation.OfferDetailRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OfferDetailState(
    val isLoading: Boolean = true,
    val offer: Offer? = null,
    val messages: List<OfferMessage> = emptyList(),
    val error: UiText? = null,
    val isRefreshing: Boolean = false,
    val draft: String = "",
    val isSending: Boolean = false,
    val isBusy: Boolean = false,
    val sheetError: UiText? = null,
    val closeSheetSignal: Int = 0,
)

/**
 * Detail negosiasi: ringkasan harga, aksi sesuai peran & status (REQ-OFR-05, 06),
 * dan thread pesan dengan polling 10 detik (REQ-OFR-08).
 */
class OfferDetailViewModel(
    private val repository: OfferRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val offerId = savedStateHandle.toRoute<OfferDetailRoute>().id
    private val _state = MutableStateFlow(OfferDetailState())
    val state: StateFlow<OfferDetailState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            val offer = repository.detail(offerId)
            val messages = repository.messages(offerId)
            _state.update { s ->
                when (offer) {
                    is ApiResult.Success -> s.copy(
                        isLoading = false,
                        isRefreshing = false,
                        offer = offer.data,
                        error = null,
                        messages = (messages as? ApiResult.Success)?.data ?: s.messages,
                    )
                    is ApiResult.Error -> s.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = if (s.offer == null) offer.message else null,
                    )
                }
            }
        }
    }

    /** Pull-to-refresh pada thread. */
    fun refresh() {
        _state.update { it.copy(isRefreshing = true) }
        load()
    }

    /** Dipanggil setiap 10 detik selama layar terbuka. */
    fun poll() {
        if (_state.value.isSending || _state.value.isBusy) return
        load()
    }

    fun onDraftChange(value: String) = _state.update { it.copy(draft = value.take(MESSAGE_MAX)) }

    fun sendMessage() {
        val text = _state.value.draft.trim()
        if (text.isEmpty() || _state.value.isSending) return
        _state.update { it.copy(isSending = true) }
        viewModelScope.launch {
            when (val result = repository.sendMessage(offerId, text)) {
                is ApiResult.Success -> _state.update {
                    it.copy(isSending = false, draft = "", messages = it.messages + result.data)
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isSending = false) }
                    showMessage(result.message)
                }
            }
        }
    }

    /** Penjual: accept/reject/counter. Pembeli pada tawar balik: accept/reject. */
    fun respond(action: String, counterPrice: Long? = null) = runAction {
        repository.respond(offerId, action, counterPrice)
    }

    /** Pembeli: ubah harga (Menunggu) atau tawar ulang (Ditawar Balik). */
    fun updatePrice(price: Long, message: String) = runAction { repository.update(offerId, price, message) }

    /** Pembeli: batalkan penawaran (REQ-OFR-06). */
    fun cancel() = runAction { repository.cancel(offerId) }

    fun clearSheetError() = _state.update { it.copy(sheetError = null) }

    private fun runAction(block: suspend () -> ApiResult<Offer>) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, sheetError = null) }
        viewModelScope.launch {
            when (val result = block()) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isBusy = false, offer = result.data, closeSheetSignal = it.closeSheetSignal + 1) }
                    showMessage(result.messageOr(UiText.Res(R.string.offer_updated)))
                    load()
                }
                is ApiResult.Error -> {
                    val fieldError = result.fieldErrors["counterPrice"] ?: result.fieldErrors["offeredPrice"]
                    _state.update { it.copy(isBusy = false, sheetError = fieldError?.let { e -> UiText.Raw(e) } ?: result.message) }
                }
            }
        }
    }

    companion object {
        const val MESSAGE_MAX = 500
        const val POLL_INTERVAL_MS = 10_000L

        val Factory = viewModelFactory {
            initializer { OfferDetailViewModel(container().offerRepository, createSavedStateHandle()) }
        }
    }
}
