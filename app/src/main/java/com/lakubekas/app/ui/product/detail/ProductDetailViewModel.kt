package com.lakubekas.app.ui.product.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.data.model.ProductDetail
import com.lakubekas.app.data.repository.AdminRepository
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.data.repository.FavoriteRepository
import com.lakubekas.app.data.repository.OfferRepository
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.data.repository.ReportRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.navigation.AppMode
import com.lakubekas.app.ui.navigation.ProductDetailRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductDetailUiState(
    val isLoading: Boolean = true,
    val product: ProductDetail? = null,
    val error: UiText? = null,
    /** Aksi yang sedang berjalan (kirim tawaran, laporan, arsip, hapus, blokir). */
    val isBusy: Boolean = false,
    /** Error dari server untuk ditampilkan di dalam sheet yang terbuka. */
    val sheetError: UiText? = null,
    /** Sheet ditutup setelah aksi berhasil. */
    val closeSheetSignal: Int = 0,
)

/** Detail barang (REQ-SRC-05, REQ-SRC-06) beserta aksi favorit, tawar, lapor, kelola, dan moderasi. */
class ProductDetailViewModel(
    authRepository: AuthRepository,
    private val productRepository: ProductRepository,
    private val favoriteRepository: FavoriteRepository,
    private val offerRepository: OfferRepository,
    private val reportRepository: ReportRepository,
    private val adminRepository: AdminRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val productId = savedStateHandle.toRoute<ProductDetailRoute>().id

    val mode: StateFlow<AppMode> = authRepository.session
        .map { session ->
            when {
                session == null -> AppMode.Guest
                session.user.isAdmin -> AppMode.Admin
                else -> AppMode.Member
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppMode.Guest)

    private val _state = MutableStateFlow(ProductDetailUiState())
    val state: StateFlow<ProductDetailUiState> = _state.asStateFlow()

    private var loadedOnce = false

    /** Dimuat ulang setiap kali layar tampil agar status penawaran/transaksi selalu terbaru. */
    fun onResume() {
        load(showLoading = !loadedOnce)
    }

    fun load(showLoading: Boolean = true) {
        if (showLoading) _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = productRepository.detail(productId)) {
                is ApiResult.Success -> {
                    loadedOnce = true
                    _state.update { it.copy(isLoading = false, product = result.data, error = null) }
                }
                is ApiResult.Error -> _state.update {
                    if (it.product == null) it.copy(isLoading = false, error = result.message) else it.copy(isLoading = false)
                }
            }
        }
    }

    fun toggleFavorite() {
        val product = _state.value.product ?: return
        viewModelScope.launch {
            when (val result = favoriteRepository.toggle(product.id, product.favoriteId)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(product = it.product?.copy(favoriteId = result.data)) }
                    showMessage(UiText.Res(if (result.data != null) R.string.favorite_added else R.string.favorite_removed))
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    /** REQ-OFR-01: kirim penawaran lalu buka detail negosiasi. */
    fun sendOffer(price: Long, message: String) = runAction {
        when (val result = offerRepository.create(productId, price, message)) {
            is ApiResult.Success -> {
                closeSheet()
                send(UiEvent.ShowMessage(result.messageOr(UiText.Res(R.string.offer_sent))))
                send(UiEvent.OpenOffer(result.data.id))
            }
            is ApiResult.Error -> sheetError(result.fieldErrors["offeredPrice"]?.let { UiText.Raw(it) } ?: result.message)
        }
    }

    /** REQ-RPT-01 */
    fun sendReport(reason: String, description: String) = runAction {
        when (val result = reportRepository.create(productId, reason, description)) {
            is ApiResult.Success -> {
                closeSheet()
                showMessage(result.messageOr(UiText.Res(R.string.report_sent)))
            }
            is ApiResult.Error -> sheetError(result.message)
        }
    }

    /** REQ-PRD-05 (pemilik) */
    fun setArchived(archived: Boolean) = runAction {
        when (val result = productRepository.setArchived(productId, archived)) {
            is ApiResult.Success -> {
                _state.update { it.copy(product = result.data) }
                closeSheet()
                showMessage(result.messageOr(UiText.Res(R.string.product_saved)))
            }
            is ApiResult.Error -> sheetError(result.message)
        }
    }

    /** REQ-PRD-06 (pemilik) */
    fun delete() = runAction {
        when (val result = productRepository.delete(productId)) {
            is ApiResult.Success -> {
                closeSheet()
                send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.product_deleted))))
            }
            is ApiResult.Error -> sheetError(result.message)
        }
    }

    /** REQ-RPT-06 (Admin) */
    fun setBlocked(blocked: Boolean, reason: String?) = runAction {
        when (val result = adminRepository.setProductBlocked(productId, blocked, reason)) {
            is ApiResult.Success -> {
                closeSheet()
                showMessage(result.messageOr(UiText.Res(R.string.product_saved)))
                load(showLoading = false)
            }
            is ApiResult.Error -> sheetError(result.fieldErrors["reason"]?.let { UiText.Raw(it) } ?: result.message)
        }
    }

    fun clearSheetError() = _state.update { it.copy(sheetError = null) }

    private fun runAction(block: suspend () -> Unit) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, sheetError = null) }
        viewModelScope.launch {
            block()
            _state.update { it.copy(isBusy = false) }
        }
    }

    private fun closeSheet() = _state.update { it.copy(closeSheetSignal = it.closeSheetSignal + 1, sheetError = null) }

    private fun sheetError(message: UiText) = _state.update { it.copy(sheetError = message) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                ProductDetailViewModel(
                    c.authRepository, c.productRepository, c.favoriteRepository, c.offerRepository,
                    c.reportRepository, c.adminRepository, createSavedStateHandle(),
                )
            }
        }
    }
}
