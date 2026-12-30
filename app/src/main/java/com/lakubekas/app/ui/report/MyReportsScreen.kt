package com.lakubekas.app.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Labels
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
import com.lakubekas.app.ui.common.ReportStatusBadge
import com.lakubekas.app.ui.components.ChipRow
import com.lakubekas.app.ui.components.InputSheet
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReportActionState(val isBusy: Boolean = false, val error: UiText? = null, val closeSignal: Int = 0)

/** "Laporan Saya": daftar, ubah keterangan, tarik laporan yang masih Terbuka (REQ-RPT-02..04). */
class MyReportsViewModel(private val repository: ReportRepository) : BaseViewModel() {

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()
    private val _action = MutableStateFlow(ReportActionState())
    val action: StateFlow<ReportActionState> = _action.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page ->
        repository.list(_status.value.ifEmpty { null }, null, "", page)
    }
    val listState: StateFlow<PagedState<Report>> = list.state

    fun onResume() = list.refresh()

    fun onStatus(value: String) {
        _status.value = value
        list.reload()
    }

    fun updateDescription(report: Report, description: String) = act {
        when (val result = repository.updateDescription(report.id, description)) {
            is ApiResult.Success -> {
                list.updateItems { items -> items.map { if (it.id == report.id) result.data else it } }
                success(result.messageOr(UiText.Res(R.string.report_updated)))
            }
            is ApiResult.Error -> _action.update { it.copy(isBusy = false, error = result.message) }
        }
    }

    fun withdraw(report: Report) = act {
        when (val result = repository.delete(report.id)) {
            is ApiResult.Success -> {
                list.updateItems { items -> items.filterNot { it.id == report.id } }
                success(result.messageOr(UiText.Res(R.string.report_withdrawn)))
            }
            is ApiResult.Error -> _action.update { it.copy(isBusy = false, error = result.message) }
        }
    }

    private fun success(message: UiText) {
        _action.update { ReportActionState(closeSignal = it.closeSignal + 1) }
        showMessage(message)
    }

    private fun act(block: suspend () -> Unit) {
        if (_action.value.isBusy) return
        _action.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch { block() }
    }

    fun refresh() = list.refresh(pullToRefresh = true)
    fun loadMore() = list.loadMore()

    companion object {
        val Factory = viewModelFactory { initializer { MyReportsViewModel(container().reportRepository) } }
    }
}

private enum class ReportAction { Edit, Withdraw }

@Composable
fun MyReportsScreen(
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: MyReportsViewModel = viewModel(factory = MyReportsViewModel.Factory),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    var target by rememberSaveable { mutableStateOf<Int?>(null) }
    var mode by rememberSaveable { mutableStateOf<ReportAction?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LaunchedEffect(action.closeSignal) { mode = null }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_my_reports), onBack = onBack)
        ChipRow(
            options = listOf("" to stringResource(R.string.filter_all)) +
                Labels.REPORT_STATUSES.map { it to stringResource(Labels.reportStatus(it)) },
            selected = status,
            onSelect = viewModel::onStatus,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.Flag,
            emptyTitle = stringResource(R.string.my_reports_empty_title),
            emptyMessage = stringResource(R.string.my_reports_empty_message),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f),
        ) { report ->
            LbCard(onClick = { onOpenProduct(report.product.id) }, modifier = Modifier.padding(vertical = 6.dp)) {
                ProductMiniRow(
                    title = report.product.title,
                    thumbnailUrl = report.product.thumbnailUrl,
                    subtitle = stringResource(Labels.reportReason(report.reason)) + " · " + DateFormats.date(report.createdAt),
                    trailing = { ReportStatusBadge(report.status) },
                )
                Text(report.description, style = MaterialTheme.typography.bodyMedium)
                report.adminNote?.takeIf { it.isNotBlank() }?.let {
                    Text(stringResource(R.string.report_admin_note, it), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
                if (report.status == "open") {
                    Row(horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            target = report.id
                            mode = ReportAction.Edit
                        }) { Text(stringResource(R.string.action_edit), color = Ink) }
                        TextButton(onClick = {
                            target = report.id
                            mode = ReportAction.Withdraw
                        }) { Text(stringResource(R.string.report_withdraw), color = Danger) }
                    }
                }
            }
        }
    }

    val report = list.items.firstOrNull { it.id == target }
    if (report != null) {
        when (mode) {
            ReportAction.Edit -> InputSheet(
                title = stringResource(R.string.report_edit_title),
                message = report.product.title,
                confirmText = stringResource(R.string.action_save),
                placeholder = stringResource(R.string.report_description_placeholder),
                initialValue = report.description,
                loading = action.isBusy,
                serverError = action.error?.asString(),
                transform = { it.take(500) },
                validate = { value -> Validators.reportDescription(value)?.let { stringResource(it) } },
                onConfirm = { viewModel.updateDescription(report, it) },
                onDismiss = { mode = null },
            )
            ReportAction.Withdraw -> LbConfirmSheet(
                title = stringResource(R.string.report_withdraw_title),
                message = action.error?.asString() ?: stringResource(R.string.report_withdraw_message),
                confirmText = stringResource(R.string.report_withdraw_yes),
                loading = action.isBusy,
                onConfirm = { viewModel.withdraw(report) },
                onDismiss = { mode = null },
            )
            null -> Unit
        }
    }
}
