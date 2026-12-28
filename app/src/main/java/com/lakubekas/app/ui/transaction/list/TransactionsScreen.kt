package com.lakubekas.app.ui.transaction.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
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
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.data.model.Transaction
import com.lakubekas.app.data.model.TransactionFilter
import com.lakubekas.app.data.repository.TransactionRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.TransactionStatusBadge
import com.lakubekas.app.ui.components.ChipRow
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbDatePickerDialog
import com.lakubekas.app.ui.components.LbTabs
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.navigation.TransactionsRoute
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Daftar transaksi tab Pembelian/Penjualan, filter status & rentang tanggal, cari kode/judul (REQ-TRX-04, 08). */
class TransactionsViewModel(
    private val repository: TransactionRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val route = savedStateHandle.toRoute<TransactionsRoute>()
    private val _filter = MutableStateFlow(TransactionFilter(role = if (route.asSeller) "seller" else "buyer"))
    val filter: StateFlow<TransactionFilter> = _filter.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page -> repository.list(_filter.value, page) }
    val listState: StateFlow<PagedState<Transaction>> = list.state
    private var debounce: Job? = null

    fun onResume() = list.refresh()

    fun selectRole(role: String) = updateFilter { it.copy(role = role) }
    fun selectStatus(status: String) = updateFilter { it.copy(status = status.ifEmpty { null }) }
    fun setDateFrom(date: LocalDate?) = updateFilter { it.copy(dateFrom = date) }
    fun setDateTo(date: LocalDate?) = updateFilter { it.copy(dateTo = date) }

    fun onQueryChange(value: String) {
        _filter.update { it.copy(query = value) }
        debounce?.cancel()
        debounce = viewModelScope.launch {
            delay(400)
            list.reload()
        }
    }

    private fun updateFilter(transform: (TransactionFilter) -> TransactionFilter) {
        _filter.update(transform)
        list.reload()
    }

    fun refresh() = list.refresh(pullToRefresh = true)
    fun loadMore() = list.loadMore()

    companion object {
        val Factory = viewModelFactory {
            initializer { TransactionsViewModel(container().transactionRepository, createSavedStateHandle()) }
        }
    }
}

private enum class DateTarget { From, To }

@Composable
fun TransactionsScreen(
    onBack: () -> Unit,
    onOpenTransaction: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: TransactionsViewModel = viewModel(factory = TransactionsViewModel.Factory),
) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()
    var dateTarget by rememberSaveable { mutableStateOf<DateTarget?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_transactions), onBack = onBack)
        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LbTabs(
                tabs = listOf(stringResource(R.string.trx_tab_buying), stringResource(R.string.trx_tab_selling)),
                selectedIndex = if (filter.role == "seller") 1 else 0,
                onSelect = { viewModel.selectRole(if (it == 1) "seller" else "buyer") },
            )
            SearchField(value = filter.query, onValueChange = viewModel::onQueryChange, placeholder = stringResource(R.string.trx_search))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LbButton(
                    text = filter.dateFrom?.let { DateFormats.date(it) } ?: stringResource(R.string.trx_date_from),
                    onClick = { dateTarget = DateTarget.From },
                    style = if (filter.dateFrom != null) LbButtonStyle.Primary else LbButtonStyle.Gray,
                    modifier = Modifier.weight(1f),
                )
                LbButton(
                    text = filter.dateTo?.let { DateFormats.date(it) } ?: stringResource(R.string.trx_date_to),
                    onClick = { dateTarget = DateTarget.To },
                    style = if (filter.dateTo != null) LbButtonStyle.Primary else LbButtonStyle.Gray,
                    modifier = Modifier.weight(1f),
                )
                if (filter.dateFrom != null || filter.dateTo != null) {
                    LbButton(
                        text = stringResource(R.string.filter_reset),
                        onClick = {
                            viewModel.setDateFrom(null)
                            viewModel.setDateTo(null)
                        },
                        style = LbButtonStyle.Outline,
                    )
                }
            }
        }
        ChipRow(
            options = listOf("" to stringResource(R.string.filter_all)) +
                Labels.TRANSACTION_STATUSES.map { it to stringResource(Labels.transactionStatus(it)) },
            selected = filter.status.orEmpty(),
            onSelect = viewModel::selectStatus,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
            emptyTitle = stringResource(R.string.trx_empty_title),
            emptyMessage = stringResource(R.string.trx_empty_message),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f),
        ) { trx -> TransactionItem(trx = trx, onClick = { onOpenTransaction(trx.id) }) }
    }

    dateTarget?.let { target ->
        LbDatePickerDialog(
            initial = if (target == DateTarget.From) filter.dateFrom else filter.dateTo,
            allowFuture = false,
            onPicked = {
                if (target == DateTarget.From) viewModel.setDateFrom(it) else viewModel.setDateTo(it)
                dateTarget = null
            },
            onDismiss = { dateTarget = null },
        )
    }
}

@Composable
private fun TransactionItem(trx: Transaction, onClick: () -> Unit) {
    LbCard(onClick = onClick, modifier = Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(trx.code, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            TransactionStatusBadge(trx.status)
        }
        ProductMiniRow(
            title = trx.product.title,
            thumbnailUrl = trx.product.thumbnailUrl,
            subtitle = stringResource(if (trx.isBuyer) R.string.offers_seller_label else R.string.offers_buyer_label, trx.counterpart.name),
            imageSize = 56.dp,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(DateFormats.dateTime(trx.createdAt), style = MaterialTheme.typography.bodySmall, color = InkSecondary, modifier = Modifier.weight(1f))
            Text(Formatters.rupiah(trx.finalPrice), style = MaterialTheme.typography.titleSmall)
        }
    }
}
