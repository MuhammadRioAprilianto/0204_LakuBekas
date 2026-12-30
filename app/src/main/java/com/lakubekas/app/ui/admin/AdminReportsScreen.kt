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
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.Report
import com.lakubekas.app.data.repository.ReportRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.ProductStatusBadge
import com.lakubekas.app.ui.common.ReportStatusBadge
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
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.SectionHeader
import com.lakubekas.app.ui.navigation.ReportDetailRoute
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =================================== Daftar laporan ===================================

/** Daftar laporan Admin: filter status & alasan, cari judul barang / nama pelapor (REQ-RPT-02, REQ-RPT-05). */
class AdminReportsViewModel(private val repository: ReportRepository) : BaseViewModel() {

    private val _status = MutableStateFlow("open")
    val status: StateFlow<String> = _status.asStateFlow()
    private val _reason = MutableStateFlow("")
    val reason: StateFlow<String> = _reason.asStateFlow()
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page ->
        repository.list(_status.value.ifEmpty { null }, _reason.value.ifEmpty { null }, _query.value, page)
    }
    val listState: StateFlow<PagedState<Report>> = list.state
    private var debounce: Job? = null

    fun onResume() = list.refresh()

    fun onStatus(value: String) {
        _status.value = value
        list.reload()
    }

    fun onReason(value: String) {
        _reason.value = value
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
        val Factory = viewModelFactory { initializer { AdminReportsViewModel(container().reportRepository) } }
    }
}

@Composable
fun AdminReportsScreen(
    onOpenReport: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: AdminReportsViewModel = viewModel(factory = AdminReportsViewModel.Factory),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val reason by viewModel.reason.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_admin_reports))
        SearchField(
            value = query,
            onValueChange = viewModel::onQuery,
            placeholder = stringResource(R.string.reports_search),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        ChipRow(
            options = listOf("" to stringResource(R.string.filter_all)) +
                Labels.REPORT_STATUSES.map { it to stringResource(Labels.reportStatus(it)) },
            selected = status,
            onSelect = viewModel::onStatus,
            modifier = Modifier.padding(top = 10.dp),
        )
        ChipRow(
            options = listOf("" to stringResource(R.string.reports_all_reasons)) +
                Labels.REPORT_REASONS.map { it to stringResource(Labels.reportReason(it)) },
            selected = reason,
            onSelect = viewModel::onReason,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.Flag,
            emptyTitle = stringResource(R.string.reports_empty_title),
            emptyMessage = stringResource(R.string.reports_empty_message),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f),
        ) { report -> ReportRow(report = report, onClick = { onOpenReport(report.id) }) }
    }
}

// =================================== Detail laporan ===================================

data class ReportDetailState(
    val isLoading: Boolean = true,
    val report: Report? = null,
    val error: UiText? = null,
    val isBusy: Boolean = false,
    val sheetError: UiText? = null,
    val closeSignal: Int = 0,
)

/**
 * Tindak lanjut laporan (REQ-RPT-03, 04, 06): tandai ditinjau, blokir iklan, tangguhkan penjual,
 * selesai tanpa tindakan, tolak, atau hapus laporan spam.
 */
class ReportDetailViewModel(
    private val repository: ReportRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val reportId = savedStateHandle.toRoute<ReportDetailRoute>().id
    private val _state = MutableStateFlow(ReportDetailState())
    val state: StateFlow<ReportDetailState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            when (val result = repository.detail(reportId)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, report = result.data, error = null) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = if (it.report == null) result.message else null) }
            }
        }
    }

    fun moderate(status: String, note: String, action: String? = null) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, sheetError = null) }
        viewModelScope.launch {
            when (val result = repository.moderate(reportId, status, note, action)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isBusy = false, report = result.data, closeSignal = it.closeSignal + 1) }
                    showMessage(result.messageOr(UiText.Res(R.string.report_updated)))
                }
                is ApiResult.Error -> _state.update {
                    it.copy(isBusy = false, sheetError = result.fieldErrors.values.firstOrNull()?.let { e -> UiText.Raw(e) } ?: result.message)
                }
            }
        }
    }

    fun delete() {
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            when (val result = repository.delete(reportId)) {
                is ApiResult.Success -> send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.report_deleted))))
                is ApiResult.Error -> _state.update { it.copy(isBusy = false, sheetError = result.message) }
            }
        }
    }

    fun clearSheetError() = _state.update { it.copy(sheetError = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer { ReportDetailViewModel(container().reportRepository, createSavedStateHandle()) }
        }
    }
}

private enum class ModerationSheet { Reviewed, Block, Suspend, Resolve, Reject, Delete }

@Composable
fun ReportDetailScreen(
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onOpenUser: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ReportDetailViewModel = viewModel(factory = ReportDetailViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<ModerationSheet?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    LaunchedEffect(state.closeSignal) { if (state.closeSignal > 0) sheet = null }
    CollectEvents(viewModel.events, onShowMessage, onFinish = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_report_detail), onBack = onBack) {
            IconButton(onClick = {
                viewModel.clearSheetError()
                sheet = ModerationSheet.Delete
            }) { Icon(Icons.Outlined.Delete, stringResource(R.string.report_delete_spam), tint = Danger) }
        }
        val report = state.report
        when {
            state.isLoading && report == null -> LoadingView()
            report == null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = viewModel::load)
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row {
                    Text(
                        stringResource(Labels.reportReason(report.reason)),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    ReportStatusBadge(report.status)
                }
                LbCard(onClick = { onOpenProduct(report.product.id) }) {
                    ProductMiniRow(
                        title = report.product.title,
                        thumbnailUrl = report.product.thumbnailUrl,
                        subtitle = stringResource(R.string.report_open_product),
                        trailing = { ProductStatusBadge(report.product.status) },
                    )
                    report.product.blockReason?.let {
                        Text(stringResource(R.string.detail_blocked_reason, it), color = Danger, style = MaterialTheme.typography.bodySmall)
                    }
                }
                LbCard(onClick = { onOpenUser(report.product.sellerId) }) {
                    SectionHeader(title = stringResource(R.string.report_seller))
                    Row {
                        Text(report.product.sellerName.orEmpty(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        UserStatusBadge(report.product.sellerStatus)
                    }
                }
                LbCard {
                    InfoRow(stringResource(R.string.report_reporter), report.reporter.name)
                    InfoRow(stringResource(R.string.report_created), DateFormats.dateTime(report.createdAt))
                    InfoRow(stringResource(R.string.report_updated_at), DateFormats.dateTime(report.updatedAt))
                    Text(stringResource(R.string.report_description), style = MaterialTheme.typography.titleSmall)
                    Text(report.description, style = MaterialTheme.typography.bodyMedium)
                    report.adminNote?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.report_admin_note, it), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
                SectionHeader(title = stringResource(R.string.report_actions))
                if (report.status == "open") {
                    LbButton(
                        text = stringResource(R.string.report_mark_reviewed),
                        onClick = { sheet = ModerationSheet.Reviewed },
                        style = LbButtonStyle.Gray,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (report.product.status != "blocked") {
                    LbButton(
                        text = stringResource(R.string.report_block_product),
                        onClick = { sheet = ModerationSheet.Block },
                        style = LbButtonStyle.Danger,
                        leadingIcon = Icons.Outlined.Block,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (report.product.sellerStatus != "suspended") {
                    LbButton(
                        text = stringResource(R.string.report_suspend_seller),
                        onClick = { sheet = ModerationSheet.Suspend },
                        style = LbButtonStyle.Danger,
                        leadingIcon = Icons.Outlined.PersonOff,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LbButton(
                        text = stringResource(R.string.report_reject),
                        onClick = { sheet = ModerationSheet.Reject },
                        style = LbButtonStyle.Outline,
                        modifier = Modifier.weight(1f),
                    )
                    LbButton(
                        text = stringResource(R.string.report_resolve),
                        onClick = { sheet = ModerationSheet.Resolve },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    val error = state.sheetError?.asString()
    val noteValidator: @Composable (String) -> String? = { value -> Validators.reason(value)?.let { stringResource(it) } }
    when (sheet) {
        ModerationSheet.Reviewed -> InputSheet(
            title = stringResource(R.string.report_mark_reviewed),
            confirmText = stringResource(R.string.action_save),
            placeholder = stringResource(R.string.report_note_optional),
            loading = state.isBusy,
            serverError = error,
            onConfirm = { viewModel.moderate("reviewed", it) },
            onDismiss = { sheet = null },
        )
        ModerationSheet.Block -> InputSheet(
            title = stringResource(R.string.report_block_product),
            message = stringResource(R.string.report_block_message),
            confirmText = stringResource(R.string.admin_block_yes),
            placeholder = stringResource(R.string.field_reason),
            loading = state.isBusy,
            serverError = error,
            validate = noteValidator,
            onConfirm = { viewModel.moderate("resolved", it, ReportRepository.ACTION_BLOCK_PRODUCT) },
            onDismiss = { sheet = null },
        )
        ModerationSheet.Suspend -> InputSheet(
            title = stringResource(R.string.report_suspend_seller),
            message = stringResource(R.string.report_suspend_message),
            confirmText = stringResource(R.string.admin_suspend_yes),
            placeholder = stringResource(R.string.field_reason),
            loading = state.isBusy,
            serverError = error,
            validate = noteValidator,
            onConfirm = { viewModel.moderate("resolved", it, ReportRepository.ACTION_SUSPEND_SELLER) },
            onDismiss = { sheet = null },
        )
        ModerationSheet.Resolve -> InputSheet(
            title = stringResource(R.string.report_resolve),
            message = stringResource(R.string.report_resolve_message),
            confirmText = stringResource(R.string.action_save),
            placeholder = stringResource(R.string.report_note_optional),
            loading = state.isBusy,
            serverError = error,
            onConfirm = { viewModel.moderate("resolved", it) },
            onDismiss = { sheet = null },
        )
        ModerationSheet.Reject -> InputSheet(
            title = stringResource(R.string.report_reject),
            message = stringResource(R.string.report_reject_message),
            confirmText = stringResource(R.string.report_reject),
            placeholder = stringResource(R.string.field_reason),
            loading = state.isBusy,
            serverError = error,
            validate = noteValidator,
            onConfirm = { viewModel.moderate("rejected", it) },
            onDismiss = { sheet = null },
        )
        ModerationSheet.Delete -> LbConfirmSheet(
            title = stringResource(R.string.report_delete_title),
            message = error ?: stringResource(R.string.report_delete_message),
            confirmText = stringResource(R.string.report_delete_yes),
            loading = state.isBusy,
            onConfirm = viewModel::delete,
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}
