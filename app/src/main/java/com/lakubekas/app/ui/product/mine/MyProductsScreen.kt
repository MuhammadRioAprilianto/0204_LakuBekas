package com.lakubekas.app.ui.product.mine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.data.model.ProductSummary
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.ProductStatusBadge
import com.lakubekas.app.ui.components.ChipRow
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** "Barang Saya" dengan tab status dan pencarian judul (REQ-PRD-03, REQ-PRD-07). */
class MyProductsViewModel(private val repository: ProductRepository) : BaseViewModel() {

    private val _status = MutableStateFlow("active")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page -> repository.mine(_status.value, _query.value, page) }
    val listState: StateFlow<PagedState<ProductSummary>> = list.state
    private var debounce: Job? = null

    fun onResume() = list.refresh()

    fun onStatusChange(value: String) {
        _status.value = value
        list.reload()
    }

    fun onQueryChange(value: String) {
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
        val Factory = viewModelFactory { initializer { MyProductsViewModel(container().productRepository) } }
    }
}

@Composable
fun MyProductsScreen(
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onSell: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: MyProductsViewModel = viewModel(factory = MyProductsViewModel.Factory),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_my_products), onBack = onBack) {
            IconButton(onClick = onSell) { Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.title_sell), tint = Ink) }
        }
        SearchField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            placeholder = stringResource(R.string.my_products_search),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        ChipRow(
            options = Labels.PRODUCT_STATUSES.map { it to stringResource(Labels.productStatus(it)) },
            selected = status,
            onSelect = viewModel::onStatusChange,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.Inventory2,
            emptyTitle = stringResource(R.string.my_products_empty_title),
            emptyMessage = stringResource(R.string.my_products_empty_message, stringResource(Labels.productStatus(status))),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f),
        ) { product ->
            MyProductItem(product = product, onClick = { onOpenProduct(product.id) })
        }
    }
}

@Composable
private fun MyProductItem(product: ProductSummary, onClick: () -> Unit) {
    LbCard(onClick = onClick, modifier = Modifier.padding(vertical = 6.dp)) {
        ProductMiniRow(
            title = product.title,
            thumbnailUrl = product.thumbnailUrl,
            subtitle = Formatters.rupiah(product.price),
            trailing = { ProductStatusBadge(product.status) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.detail_views, product.viewCount), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            if ((product.offerCount ?: 0) > 0) {
                Text(
                    stringResource(R.string.my_products_offers, product.offerCount ?: 0),
                    style = MaterialTheme.typography.labelMedium,
                    color = Ink,
                )
            }
            Text(
                stringResource(R.string.my_products_updated, DateFormats.date(product.updatedAt)),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
            )
        }
        if (product.status == "blocked") {
            Text(
                stringResource(R.string.detail_blocked_reason, product.blockReason ?: "-"),
                color = Danger,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
