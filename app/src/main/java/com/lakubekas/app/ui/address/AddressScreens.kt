package com.lakubekas.app.ui.address

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.core.util.toUiText
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.data.model.Address
import com.lakubekas.app.data.model.AddressRequest
import com.lakubekas.app.data.repository.AddressRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.RegionPickerSheet
import com.lakubekas.app.ui.components.EmptyView
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.LabeledField
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbRefreshBox
import com.lakubekas.app.ui.components.LbSwitchRow
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.SelectField
import com.lakubekas.app.ui.components.StatusBadge
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.StatusInfoBg
import com.lakubekas.app.ui.theme.StatusInfoInk
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =================================== Alamat Saya ===================================

data class AddressesState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<Address> = emptyList(),
    val error: UiText? = null,
    val query: String = "",
    val deleting: Address? = null,
    val isDeleting: Boolean = false,
    val deleteError: UiText? = null,
)

/** Daftar alamat: alamat utama di atas, cari, hapus (REQ-PRF-04, 06, 07). */
class AddressesViewModel(private val repository: AddressRepository) : BaseViewModel() {

    private val _state = MutableStateFlow(AddressesState())
    val state: StateFlow<AddressesState> = _state.asStateFlow()
    private var debounce: Job? = null

    fun load(pull: Boolean = false) {
        _state.update { it.copy(isRefreshing = pull, error = null) }
        viewModelScope.launch {
            when (val result = repository.list(_state.value.query)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, isRefreshing = false, items = result.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, isRefreshing = false, error = result.message) }
            }
        }
    }

    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        debounce?.cancel()
        debounce = viewModelScope.launch {
            delay(350)
            load()
        }
    }

    fun askDelete(address: Address?) = _state.update { it.copy(deleting = address, deleteError = null) }

    fun confirmDelete() {
        val target = _state.value.deleting ?: return
        _state.update { it.copy(isDeleting = true, deleteError = null) }
        viewModelScope.launch {
            when (val result = repository.delete(target.id)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isDeleting = false, deleting = null) }
                    showMessage(result.messageOr(UiText.Res(R.string.address_deleted)))
                    load()
                }
                // REQ-PRF-06: alamat yang dipakai transaksi aktif ditolak dengan pesan penjelasan
                is ApiResult.Error -> _state.update { it.copy(isDeleting = false, deleteError = result.message) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { AddressesViewModel(container().addressRepository) } }
    }
}

@Composable
fun AddressesScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: AddressesViewModel = viewModel(factory = AddressesViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_addresses), onBack = onBack) {
            IconButton(onClick = onAdd) { Icon(Icons.Outlined.Add, stringResource(R.string.address_add), tint = Ink) }
        }
        SearchField(
            value = state.query,
            onValueChange = viewModel::onQuery,
            placeholder = stringResource(R.string.address_search),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        LbRefreshBox(isRefreshing = state.isRefreshing, onRefresh = { viewModel.load(pull = true) }, modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
                state.items.isEmpty() -> EmptyView(
                    icon = Icons.Outlined.Map,
                    title = stringResource(R.string.address_empty_title),
                    message = stringResource(R.string.address_empty_message),
                    action = { LbButton(text = stringResource(R.string.address_add), onClick = onAdd, leadingIcon = Icons.Outlined.Add) },
                )
                else -> LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
                    items(state.items, key = { it.id }) { address ->
                        AddressCard(address = address, onEdit = { onEdit(address.id) }, onDelete = { viewModel.askDelete(address) })
                    }
                }
            }
        }
    }

    state.deleting?.let { target ->
        LbConfirmSheet(
            title = stringResource(R.string.address_delete_title),
            message = state.deleteError?.asString() ?: stringResource(R.string.address_delete_message, target.label),
            confirmText = stringResource(R.string.address_delete_yes),
            loading = state.isDeleting,
            onConfirm = viewModel::confirmDelete,
            onDismiss = { viewModel.askDelete(null) },
        )
    }
}

@Composable
private fun AddressCard(address: Address, onEdit: () -> Unit, onDelete: () -> Unit) {
    LbCard(modifier = Modifier.padding(vertical = 6.dp), onClick = onEdit) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Place, contentDescription = null, tint = Ink)
            Text(address.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (address.isDefault) StatusBadge(stringResource(R.string.address_default), Ink, androidx.compose.ui.graphics.Color.White)
            if (address.isMeetingPoint) StatusBadge(stringResource(R.string.address_meeting_point), StatusInfoBg, StatusInfoInk)
        }
        Text("${address.recipientName} · ${address.phone}", style = MaterialTheme.typography.bodyMedium)
        Text(
            "${address.detail}, ${address.cityName}, ${address.provinceName}",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
        )
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, stringResource(R.string.action_edit), tint = Ink) }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete), tint = Danger) }
        }
    }
}

// =================================== Form alamat ===================================

data class AddressFormState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: UiText? = null,
    val label: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val provinceId: String = "",
    val provinceName: String = "",
    val cityId: String = "",
    val cityName: String = "",
    val detail: String = "",
    val isMeetingPoint: Boolean = false,
    val isDefault: Boolean = false,
    val errors: Map<String, UiText> = emptyMap(),
    val isSaving: Boolean = false,
)

/** Tambah / ubah alamat (REQ-PRF-03, REQ-PRF-05). */
class AddressFormViewModel(
    private val repository: AddressRepository,
    private val sessionManager: SessionManager,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val addressId = savedStateHandle.toRoute<com.lakubekas.app.ui.navigation.AddressFormRoute>().id
    private val _state = MutableStateFlow(AddressFormState(isEdit = addressId > 0, isLoading = addressId > 0))
    val state: StateFlow<AddressFormState> = _state.asStateFlow()

    init {
        if (addressId > 0) load()
        else viewModelScope.launch {
            // Nama penerima dan nomor HP diisi otomatis dari profil
            sessionManager.current()?.user?.let { u ->
                _state.update { it.copy(recipientName = u.name, phone = u.phone) }
            }
        }
    }

    fun load() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.detail(addressId)) {
                is ApiResult.Success -> result.data.let { a ->
                    _state.update {
                        it.copy(
                            isLoading = false, label = a.label, recipientName = a.recipientName, phone = a.phone,
                            provinceId = a.provinceId, provinceName = a.provinceName, cityId = a.cityId, cityName = a.cityName,
                            detail = a.detail, isMeetingPoint = a.isMeetingPoint, isDefault = a.isDefault,
                        )
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, loadError = result.message) }
            }
        }
    }

    fun onLabel(v: String) = edit("label") { it.copy(label = v.take(30)) }
    fun onRecipient(v: String) = edit("recipientName") { it.copy(recipientName = v.take(50)) }
    fun onPhone(v: String) = edit("phone") { it.copy(phone = v.take(16)) }
    fun onDetail(v: String) = edit("detail") { it.copy(detail = v.take(255)) }
    fun onMeetingPoint(v: Boolean) = _state.update { it.copy(isMeetingPoint = v) }
    fun onDefault(v: Boolean) = _state.update { it.copy(isDefault = v) }

    fun onRegion(provinceId: String, provinceName: String, cityId: String, cityName: String) = _state.update {
        it.copy(
            provinceId = provinceId, provinceName = provinceName, cityId = cityId, cityName = cityName,
            errors = it.errors - "province" - "city",
        )
    }

    fun save() {
        val s = _state.value
        if (s.isSaving) return
        val errors = buildMap<String, UiText> {
            Validators.addressLabel(s.label).toUiText()?.let { put("label", it) }
            Validators.recipient(s.recipientName).toUiText()?.let { put("recipientName", it) }
            Validators.phone(s.phone).toUiText()?.let { put("phone", it) }
            if (s.cityId.isBlank()) put("city", UiText.Res(R.string.validation_region))
            Validators.addressDetail(s.detail).toUiText()?.let { put("detail", it) }
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val request = AddressRequest(
                s.label.trim(), s.recipientName.trim(), s.phone.trim(), s.provinceId, s.provinceName, s.cityId, s.cityName,
                s.detail.trim(), s.isMeetingPoint, s.isDefault,
            )
            when (val result = repository.save(addressId.takeIf { it > 0 }, request)) {
                is ApiResult.Success -> send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.address_saved))))
                is ApiResult.Error -> {
                    _state.update { it.copy(errors = result.fieldErrors.mapValues { (_, v) -> UiText.Raw(v) }) }
                    showMessage(result.message)
                }
            }
            _state.update { it.copy(isSaving = false) }
        }
    }

    private fun edit(field: String, transform: (AddressFormState) -> AddressFormState) =
        _state.update { transform(it).copy(errors = it.errors - field) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                AddressFormViewModel(c.addressRepository, c.sessionManager, createSavedStateHandle())
            }
        }
    }
}

@Composable
fun AddressFormScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: AddressFormViewModel = viewModel(factory = AddressFormViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pickRegion by rememberSaveable { mutableStateOf(false) }
    CollectEvents(viewModel.events, onShowMessage, onFinish = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(if (state.isEdit) R.string.address_edit else R.string.address_add), onBack = onBack)
        when {
            state.isLoading -> LoadingView()
            state.loadError != null -> ErrorView(message = state.loadError?.asString().orEmpty(), onRetry = viewModel::load)
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LabeledField(
                    label = stringResource(R.string.address_label),
                    value = state.label,
                    onValueChange = viewModel::onLabel,
                    placeholder = stringResource(R.string.address_label_placeholder),
                    error = state.errors["label"]?.asString(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                LabeledField(
                    label = stringResource(R.string.address_recipient),
                    value = state.recipientName,
                    onValueChange = viewModel::onRecipient,
                    placeholder = stringResource(R.string.field_name),
                    error = state.errors["recipientName"]?.asString(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                LabeledField(
                    label = stringResource(R.string.profile_phone),
                    value = state.phone,
                    onValueChange = viewModel::onPhone,
                    placeholder = stringResource(R.string.field_phone),
                    error = state.errors["phone"]?.asString(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                SelectField(
                    label = stringResource(R.string.address_region),
                    value = if (state.cityName.isNotBlank()) "${state.cityName}, ${state.provinceName}" else null,
                    placeholder = stringResource(R.string.address_region_placeholder),
                    onClick = { pickRegion = true },
                    error = (state.errors["city"] ?: state.errors["province"])?.asString(),
                    leadingIcon = Icons.Outlined.Map,
                )
                LabeledField(
                    label = stringResource(R.string.address_detail),
                    value = state.detail,
                    onValueChange = viewModel::onDetail,
                    placeholder = stringResource(R.string.address_detail_placeholder),
                    error = state.errors["detail"]?.asString(),
                    singleLine = false,
                    minLines = 3,
                )
                LbSwitchRow(
                    title = stringResource(R.string.address_meeting_point),
                    subtitle = stringResource(R.string.address_meeting_point_hint),
                    checked = state.isMeetingPoint,
                    onCheckedChange = viewModel::onMeetingPoint,
                )
                LbSwitchRow(
                    title = stringResource(R.string.address_set_default),
                    subtitle = stringResource(R.string.address_set_default_hint),
                    checked = state.isDefault,
                    onCheckedChange = viewModel::onDefault,
                )
                LbButton(
                    text = stringResource(R.string.action_save),
                    onClick = viewModel::save,
                    loading = state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.address_region_source), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }
    }

    if (pickRegion) {
        RegionPickerSheet(
            onPicked = { province, city ->
                viewModel.onRegion(province.id, province.name, city.id, city.name)
                pickRegion = false
            },
            onDismiss = { pickRegion = false },
        )
    }
}
