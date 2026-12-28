package com.lakubekas.app.ui.transaction.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.data.local.ReceiptRepository
import com.lakubekas.app.data.model.Address
import com.lakubekas.app.data.model.Transaction
import com.lakubekas.app.data.model.TransactionUpdateRequest
import com.lakubekas.app.data.repository.AddressRepository
import com.lakubekas.app.data.repository.TransactionRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.navigation.TransactionDetailRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

data class TransactionDetailState(
    val isLoading: Boolean = true,
    val transaction: Transaction? = null,
    val error: UiText? = null,
    val addresses: List<Address> = emptyList(),
    val isBusy: Boolean = false,
    val isUploading: Boolean = false,
    val sheetError: UiText? = null,
    val closeSheetSignal: Int = 0,
    /** Nama file nota bila sudah tersimpan di perangkat. */
    val receiptName: String? = null,
    val isSavingReceipt: Boolean = false,
)

/** Detail transaksi (REQ-TRX-04..07) dan nota PDF lokal (REQ-FILE-04). */
class TransactionDetailViewModel(
    private val repository: TransactionRepository,
    private val addressRepository: AddressRepository,
    private val receiptRepository: ReceiptRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val trxId = savedStateHandle.toRoute<TransactionDetailRoute>().id
    private val _state = MutableStateFlow(TransactionDetailState())
    val state: StateFlow<TransactionDetailState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            when (val result = repository.detail(trxId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        transaction = result.data,
                        error = null,
                        receiptName = if (receiptRepository.exists(result.data.code)) "${result.data.code}.pdf" else null,
                    )
                }
                is ApiResult.Error -> _state.update {
                    it.copy(isLoading = false, error = if (it.transaction == null) result.message else null)
                }
            }
        }
    }

    /** Dipakai sheet ubah jadwal/alamat. */
    fun loadAddresses() {
        viewModelScope.launch {
            val result = addressRepository.list()
            if (result is ApiResult.Success) _state.update { it.copy(addresses = result.data) }
        }
    }

    /** confirm / handover / complete (REQ-TRX-05). */
    fun changeStatus(action: String) = runAction { repository.changeStatus(trxId, action) }

    /** REQ-TRX-06: pembeli mengubah jadwal, alamat, catatan selama Menunggu Konfirmasi. */
    fun updateSchedule(addressId: Int, meeting: ZonedDateTime, note: String) {
        if (meeting.isBefore(DateFormats.now())) {
            _state.update { it.copy(sheetError = UiText.Res(R.string.validation_schedule_past)) }
            return
        }
        runAction { repository.update(trxId, TransactionUpdateRequest(addressId, DateFormats.toIso(meeting), note.trim())) }
    }

    /** REQ-TRX-07 */
    fun cancel(reason: String) = runAction { repository.cancel(trxId, reason) }

    /** REQ-TRX-06: unggah bukti transfer (dikompresi). */
    fun uploadProof(uri: Uri) {
        if (_state.value.isUploading) return
        _state.update { it.copy(isUploading = true) }
        viewModelScope.launch {
            when (val result = repository.uploadPaymentProof(trxId, uri)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isUploading = false, transaction = result.data) }
                    showMessage(result.messageOr(UiText.Res(R.string.trx_proof_uploaded)))
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isUploading = false) }
                    showMessage(result.message)
                }
            }
        }
    }

    /** REQ-FILE-04: buat nota PDF dan simpan di filesDir/receipts/. */
    fun saveReceipt() {
        val trx = _state.value.transaction ?: return
        _state.update { it.copy(isSavingReceipt = true) }
        viewModelScope.launch {
            when (val result = receiptRepository.create(trx)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isSavingReceipt = false, receiptName = result.data.name) }
                    showMessage(UiText.Res(R.string.receipt_saved))
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isSavingReceipt = false) }
                    showMessage(result.message)
                }
            }
        }
    }

    fun clearSheetError() = _state.update { it.copy(sheetError = null) }

    private fun runAction(block: suspend () -> ApiResult<Transaction>) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, sheetError = null) }
        viewModelScope.launch {
            when (val result = block()) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isBusy = false, transaction = result.data, closeSheetSignal = it.closeSheetSignal + 1) }
                    showMessage(result.messageOr(UiText.Res(R.string.trx_updated)))
                }
                is ApiResult.Error -> {
                    val field = result.fieldErrors.values.firstOrNull()
                    _state.update { it.copy(isBusy = false, sheetError = field?.let { e -> UiText.Raw(e) } ?: result.message) }
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                TransactionDetailViewModel(c.transactionRepository, c.addressRepository, c.receiptRepository, createSavedStateHandle())
            }
        }
    }
}
