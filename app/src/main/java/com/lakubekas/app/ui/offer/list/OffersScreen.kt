package com.lakubekas.app.ui.offer.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.R
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.data.model.Offer
import com.lakubekas.app.data.repository.OfferRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.OfferStatusBadge
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.relativeText
import com.lakubekas.app.ui.components.ChipRow
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbTabs
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InkTertiary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Daftar penawaran tab Masuk (sebagai penjual) dan Keluar (sebagai pembeli) — REQ-OFR-04, REQ-OFR-07. */
class OffersViewModel(private val repository: OfferRepository) : BaseViewModel() {

    private val _tab = MutableStateFlow(0)
    val tab: StateFlow<Int> = _tab.asStateFlow()

    /** "" = semua status */
    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page ->
        val role = if (_tab.value == 0) "seller" else "buyer"
        repository.list(role, _status.value.ifEmpty { null }, _query.value, page)
    }
    val listState: StateFlow<PagedState<Offer>> = list.state
    private var debounce: Job? = null

    fun onResume() = list.refresh()

    fun selectTab(index: Int) {
        _tab.value = index
        list.reload()
    }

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
        val Factory = viewModelFactory { initializer { OffersViewModel(container().offerRepository) } }
    }
}

@Composable
fun OffersScreen(
    onOpenOffer: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: OffersViewModel = viewModel(factory = OffersViewModel.Factory),
) {
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_offers))
        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LbTabs(
                tabs = listOf(stringResource(R.string.offers_tab_incoming), stringResource(R.string.offers_tab_outgoing)),
                selectedIndex = tab,
                onSelect = viewModel::selectTab,
            )
            SearchField(value = query, onValueChange = viewModel::onQueryChange, placeholder = stringResource(R.string.offers_search))
        }
        ChipRow(
            options = listOf("" to stringResource(R.string.filter_all)) +
                Labels.OFFER_STATUSES.map { it to stringResource(Labels.offerStatus(it)) },
            selected = status,
            onSelect = viewModel::onStatusChange,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.LocalOffer,
            emptyTitle = stringResource(R.string.offers_empty_title),
            emptyMessage = stringResource(if (tab == 0) R.string.offers_empty_incoming else R.string.offers_empty_outgoing),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f),
        ) { offer -> OfferItem(offer = offer, onClick = { onOpenOffer(offer.id) }) }
    }
}

@Composable
private fun OfferItem(offer: Offer, onClick: () -> Unit) {
    LbCard(onClick = onClick, modifier = Modifier.padding(vertical = 6.dp)) {
        ProductMiniRow(
            title = offer.product.title,
            thumbnailUrl = offer.product.thumbnailUrl,
            subtitle = stringResource(R.string.offers_listed_price, Formatters.rupiah(offer.product.price)),
            trailing = { OfferStatusBadge(offer.status) },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UserAvatar(name = offer.counterpart.name, avatarUrl = offer.counterpart.avatarUrl, size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (offer.isBuyer) R.string.offers_seller_label else R.string.offers_buyer_label, offer.counterpart.name),
                    style = MaterialTheme.typography.labelMedium,
                )
                offer.lastMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Formatters.rupiah(offer.currentPrice), style = MaterialTheme.typography.titleSmall)
                Text(relativeText(offer.updatedAt), style = MaterialTheme.typography.labelSmall, color = InkTertiary)
            }
        }
    }
}
