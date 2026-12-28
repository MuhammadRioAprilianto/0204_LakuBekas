package com.lakubekas.app.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.AdminUser
import com.lakubekas.app.data.model.PublicProfile
import com.lakubekas.app.data.repository.AdminRepository
import com.lakubekas.app.data.repository.UserRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.UserStatusBadge
import com.lakubekas.app.ui.components.ChipRow
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.InfoRow
import com.lakubekas.app.ui.components.InputSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.RatingSummary
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.navigation.UserDetailRoute
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =================================== Daftar pengguna ===================================

/** Kelola pengguna: cari nama/email, filter status (REQ-ADM-02). */
class AdminUsersViewModel(private val repository: AdminRepository) : BaseViewModel() {

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page ->
        repository.users(_query.value, _status.value.ifEmpty { null }, page)
    }
    val listState: StateFlow<PagedState<AdminUser>> = list.state
    private var debounce: Job? = null

    fun onResume() = list.refresh()

    fun onStatus(value: String) {
        _status.value = value
        list.reload()
    }

    fun onQuery(value: String) {
        _query.value = value
        debounce?.cancel()
        debounce = viewModelScope.launch {
            delay(400)
            list.reload()
        }
    }

    fun refresh() = list.refresh(pullToRefresh = true)
    fun loadMore() = list.loadMore()

    companion object {
        val Factory = viewModelFactory { initializer { AdminUsersViewModel(container().adminRepository) } }
    }
}

@Composable
fun AdminUsersScreen(
    onOpenUser: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: AdminUsersViewModel = viewModel(factory = AdminUsersViewModel.Factory),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_admin_users))
        SearchField(
            value = query,
            onValueChange = viewModel::onQuery,
            placeholder = stringResource(R.string.users_search),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        ChipRow(
            options = listOf(
                "" to stringResource(R.string.filter_all),
                "active" to stringResource(R.string.user_status_active),
                "suspended" to stringResource(R.string.user_status_suspended),
            ),
            selected = status,
            onSelect = viewModel::onStatus,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.Group,
            emptyTitle = stringResource(R.string.users_empty_title),
            emptyMessage = stringResource(R.string.users_empty_message),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f),
        ) { user ->
            LbCard(onClick = { onOpenUser(user.id) }, modifier = Modifier.padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UserAvatar(name = user.name, avatarUrl = user.avatarUrl, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.name, style = MaterialTheme.typography.titleSmall)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        Text(
                            stringResource(R.string.users_meta, user.productCount, DateFormats.date(user.createdAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                        )
                    }
                    UserStatusBadge(user.status)
                }
            }
        }
    }
}

// =================================== Detail pengguna ===================================

data class UserDetailState(
    val isLoading: Boolean = true,
    val profile: PublicProfile? = null,
    val error: UiText? = null,
    val isBusy: Boolean = false,
    val sheetError: UiText? = null,
    val closeSignal: Int = 0,
)

/** Detail pengguna untuk Admin: data akun dan tangguhkan/aktifkan dengan alasan (REQ-ADM-03). */
class UserDetailViewModel(
    private val userRepository: UserRepository,
    private val adminRepository: AdminRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val userId = savedStateHandle.toRoute<UserDetailRoute>().id
    private val _state = MutableStateFlow(UserDetailState())
    val state: StateFlow<UserDetailState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            when (val result = userRepository.publicProfile(userId)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, profile = result.data, error = null) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = if (it.profile == null) result.message else null) }
            }
        }
    }

    fun setStatus(status: String, reason: String?) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, sheetError = null) }
        viewModelScope.launch {
            when (val result = adminRepository.setUserStatus(userId, status, reason)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isBusy = false, closeSignal = it.closeSignal + 1) }
                    showMessage(result.messageOr(UiText.Res(R.string.user_status_saved)))
                    load()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(isBusy = false, sheetError = result.fieldErrors["reason"]?.let { e -> UiText.Raw(e) } ?: result.message)
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                UserDetailViewModel(c.userRepository, c.adminRepository, createSavedStateHandle())
            }
        }
    }
}

@Composable
fun UserDetailScreen(
    onBack: () -> Unit,
    onOpenSellerProfile: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: UserDetailViewModel = viewModel(factory = UserDetailViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showSheet by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    LaunchedEffect(state.closeSignal) { if (state.closeSignal > 0) showSheet = false }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_user_detail), onBack = onBack)
        val profile = state.profile
        when {
            state.isLoading && profile == null -> LoadingView()
            profile == null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = viewModel::load)
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UserAvatar(name = profile.name, avatarUrl = profile.avatarUrl, size = 96.dp)
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    UserStatusBadge(profile.status)
                    RatingSummary(average = Formatters.rating(profile.ratingAvg), count = profile.ratingCount)
                }
                LbCard {
                    InfoRow(stringResource(R.string.profile_email), profile.email ?: "-")
                    InfoRow(stringResource(R.string.profile_phone), profile.phone ?: "-")
                    InfoRow(stringResource(R.string.profile_city), profile.city ?: "-")
                    InfoRow(stringResource(R.string.users_joined), DateFormats.date(profile.createdAt))
                    InfoRow(stringResource(R.string.users_active_products), profile.activeProductCount.toString())
                    InfoRow(stringResource(R.string.users_sold), profile.soldCount.toString())
                }
                if (profile.status == "suspended") {
                    LbCard {
                        Text(stringResource(R.string.users_suspend_reason), style = MaterialTheme.typography.titleSmall, color = Danger)
                        Text(profile.suspendReason ?: "-", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                LbButton(
                    text = stringResource(R.string.users_view_products),
                    onClick = { onOpenSellerProfile(profile.id) },
                    style = LbButtonStyle.Outline,
                    leadingIcon = Icons.Outlined.Storefront,
                    modifier = Modifier.fillMaxWidth(),
                )
                LbButton(
                    text = stringResource(if (profile.status == "suspended") R.string.admin_activate_yes else R.string.admin_suspend_yes),
                    onClick = { showSheet = true },
                    style = if (profile.status == "suspended") LbButtonStyle.Primary else LbButtonStyle.Danger,
                    leadingIcon = if (profile.status == "suspended") Icons.Outlined.HowToReg else Icons.Outlined.PersonOff,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    val profile = state.profile ?: return
    if (showSheet) {
        if (profile.status == "suspended") {
            LbConfirmSheet(
                title = stringResource(R.string.admin_activate_title),
                message = state.sheetError?.asString() ?: stringResource(R.string.admin_activate_message, profile.name),
                confirmText = stringResource(R.string.admin_activate_yes),
                loading = state.isBusy,
                onConfirm = { viewModel.setStatus("active", null) },
                onDismiss = { showSheet = false },
            )
        } else {
            InputSheet(
                title = stringResource(R.string.admin_suspend_title),
                message = stringResource(R.string.admin_suspend_message, profile.name),
                confirmText = stringResource(R.string.admin_suspend_yes),
                placeholder = stringResource(R.string.field_reason),
                loading = state.isBusy,
                serverError = state.sheetError?.asString(),
                validate = { value -> Validators.reason(value)?.let { stringResource(it) } },
                onConfirm = { viewModel.setStatus("suspended", it) },
                onDismiss = { showSheet = false },
            )
        }
    }
}
