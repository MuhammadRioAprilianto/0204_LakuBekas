package com.lakubekas.app.ui.transaction.checkout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.data.model.Address
import com.lakubekas.app.data.model.TransactionRequest
import com.lakubekas.app.data.repository.AddressRepository
import com.lakubekas.app.data.repository.OfferRepository
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.data.repository.TransactionRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.navigation.CheckoutRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

/** Ringkasan barang yang dibeli. */
data class CheckoutItem(
    val productId: Int,
    val title: String,
    val thumbnailUrl: String?,
    val listedPrice: Long,
    val finalPrice: Long,
    val sellerName: String,
    val fromOffer: Boolean,
)

data class CheckoutState(
    val isLoading: Boolean = true,
    val loadError: UiText? = null,
    val item: CheckoutItem? = null,
    val addresses: List<Address> = emptyList(),
    val handoverMethod: String = "cod",
    val paymentMethod: String = "cash",
    val addressId: Int? = null,
    val date: LocalDate? = null,
    val hour: Int = 16,
    val minute: Int = 0,
    val note: String = "",
    val errors: Map<String, UiText> = emptyMap(),
    val isSubmitting: Boolean = false,
    val showSafetyTips: Boolean = false,
) {
    val selectedAddress: Address? get() = addresses.firstOrNull { it.id == addressId }

    fun meetingTime(): ZonedDateTime? = date?.atTime(hour, minute)?.atZone(DateFormats.WIB)
}

/** Formulir checkout (REQ-TRX-01, REQ-TRX-02) dan Tips Transaksi Aman pertama kali (NFR-SAFE-01). */
class CheckoutViewModel(
    private val productRepository: ProductRepository,
    private val offerRepository: OfferRepository,
    private val addressRepository: AddressRepository,
    private val transactionRepository: TransactionRepository,
    private val sessionManager: SessionManager,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val route = savedStateHandle.toRoute<CheckoutRoute>()
    private val _state = MutableStateFlow(CheckoutState())
    val state: StateFlow<CheckoutState> = _state.asStateFlow()

    init {
        loadItem()
        viewModelScope.launch {
            if (!sessionManager.safetyTipsSeen.first()) _state.update { it.copy(showSafetyTips = true) }
        }
    }

    fun loadItem() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            val item: ApiResult<CheckoutItem> = if (route.offerId > 0) {
                when (val result = offerRepository.detail(route.offerId)) {
                    is ApiResult.Success -> ApiResult.Success(
                        result.data.let { o ->
                            CheckoutItem(
                                productId = o.product.id,
                                title = o.product.title,
                                thumbnailUrl = o.product.thumbnailUrl,
                                listedPrice = o.product.price,
                                finalPrice = o.finalPrice ?: o.offeredPrice,
                                sellerName = o.counterpart.name,
                                fromOffer = true,
                            )
                        }
                    )
                    is ApiResult.Error -> result
                }
            } else {
                when (val result = productRepository.detail(route.productId)) {
                    is ApiResult.Success -> ApiResult.Success(
                        result.data.let { p ->
                            CheckoutItem(p.id, p.title, p.images.firstOrNull()?.url, p.price, p.price, p.seller.name, false)
                        }
                    )
                    is ApiResult.Error -> result
                }
            }
            when (item) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, item = item.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, loadError = item.message) }
            }
        }
    }

    /** Dipanggil setiap layar tampil agar alamat yang baru ditambahkan langsung muncul. */
    fun loadAddresses() {
        viewModelScope.launch {
            when (val result = addressRepository.list()) {
                is ApiResult.Success -> _state.update { s ->
                    val keep = s.addressId?.takeIf { id -> result.data.any { it.id == id } }
                    s.copy(addresses = result.data, addressId = keep ?: result.data.firstOrNull { it.isDefault }?.id ?: result.data.firstOrNull()?.id)
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    fun dismissSafetyTips() {
        _state.update { it.copy(showSafetyTips = false) }
        viewModelScope.launch { sessionManager.setSafetyTipsSeen() }
    }

    fun onHandover(value: String) = _state.update {
        // Pembayaran tunai hanya untuk COD
        val payment = if (value == "shipping" && it.paymentMethod == "cash") "transfer" else it.paymentMethod
        it.copy(handoverMethod = value, paymentMethod = payment, errors = it.errors - "handoverMethod" - "paymentMethod")
    }

    fun onPayment(value: String) = _state.update { it.copy(paymentMethod = value, errors = it.errors - "paymentMethod") }
    fun onAddress(id: Int) = _state.update { it.copy(addressId = id, errors = it.errors - "addressId") }
    fun onDate(value: LocalDate) = _state.update { it.copy(date = value, errors = it.errors - "meetingTime") }
    fun onTime(hour: Int, minute: Int) = _state.update { it.copy(hour = hour, minute = minute, errors = it.errors - "meetingTime") }
    fun onNote(value: String) = _state.update { it.copy(note = value.take(255)) }

    fun submit() {
        val s = _state.value
        val item = s.item ?: return
        if (s.isSubmitting) return
        val meeting = s.meetingTime()
        val errors = buildMap<String, UiText> {
            if (s.addressId == null) put("addressId", UiText.Res(R.string.validation_address_required))
            if (meeting == null) put("meetingTime", UiText.Res(R.string.validation_schedule_required))
            else if (meeting.isBefore(DateFormats.now())) put("meetingTime", UiText.Res(R.string.validation_schedule_past))
            if (s.handoverMethod == "shipping" && s.paymentMethod == "cash") put("paymentMethod", UiText.Res(R.string.validation_cash_cod))
        }
        if (errors.isNotEmpty() || meeting == null || s.addressId == null) {
            _state.update { it.copy(errors = errors) }
            return
        }
        val request = TransactionRequest(
            offerId = route.offerId.takeIf { it > 0 },
            productId = if (route.offerId > 0) null else item.productId,
            addressId = s.addressId,
            handoverMethod = s.handoverMethod,
            paymentMethod = s.paymentMethod,
            meetingTime = DateFormats.toIso(meeting),
            note = s.note.trim(),
        )
        _state.update { it.copy(isSubmitting = true, errors = emptyMap()) }
        viewModelScope.launch {
            when (val result = transactionRepository.create(request)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isSubmitting = false) }
                    showMessage(result.messageOr(UiText.Res(R.string.trx_created)))
                    send(UiEvent.OpenTransaction(result.data.id))
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(isSubmitting = false, errors = result.fieldErrors.mapValues { (_, v) -> UiText.Raw(v) })
                    }
                    showMessage(result.message)
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                CheckoutViewModel(
                    c.productRepository, c.offerRepository, c.addressRepository, c.transactionRepository,
                    c.sessionManager, createSavedStateHandle(),
                )
            }
        }
    }
}
