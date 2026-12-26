package com.lakubekas.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.model.ProductFilter
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.components.FieldLabel
import com.lakubekas.app.ui.components.LbBottomSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbChip
import com.lakubekas.app.ui.components.LbRefreshBox
import com.lakubekas.app.ui.components.LbSwitchRow
import com.lakubekas.app.ui.components.LbTextField
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.SheetTitle
import com.lakubekas.app.ui.home.ProductGrid
import com.lakubekas.app.ui.home.fullWidth
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary

@Composable
fun SearchScreen(
    autoFocus: Boolean,
    onOpenProduct: (Int) -> Unit,
    onRequireLogin: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory),
) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val products by viewModel.productsState.collectAsStateWithLifecycle()
    val isGuest by viewModel.isGuest.collectAsStateWithLifecycle()
    var showFilter by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    CollectEvents(viewModel.events, onShowMessage)
    LaunchedEffect(autoFocus) { if (autoFocus) runCatching { focusRequester.requestFocus() } }

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_search))
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchField(
                value = filter.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = stringResource(R.string.home_search_placeholder),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
            FilterButton(activeCount = filter.activeCount, onClick = { showFilter = true })
        }
        if (products.total > 0 && !products.isLoading) {
            Text(
                text = stringResource(R.string.search_result_count, products.total),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                modifier = Modifier.padding(start = 20.dp, top = 8.dp),
            )
        }
        LbRefreshBox(isRefreshing = products.isRefreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            ProductGrid(
                state = products,
                onOpenProduct = onOpenProduct,
                onToggleFavorite = { product -> if (isGuest) onRequireLogin() else viewModel.toggleFavorite(product) },
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadMore,
                emptyTitle = stringResource(R.string.search_empty_title),
                emptyMessage = stringResource(R.string.search_empty_message),
            ) {
                if (filter.categoryId != null) {
                    fullWidth {
                        val name = categories.firstOrNull { it.id == filter.categoryId }?.name
                        if (name != null) {
                            Text(stringResource(R.string.search_in_category, name), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }

    if (showFilter) {
        FilterSheet(
            current = filter,
            categories = categories,
            onApply = {
                showFilter = false
                viewModel.applyFilter(it)
            },
            onReset = {
                showFilter = false
                viewModel.resetFilter()
            },
            onDismiss = { showFilter = false },
        )
    }
}

/** Ikon filter dengan jumlah filter aktif (SRS 3.6). */
@Composable
private fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Box {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Ink, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Tune, contentDescription = stringResource(R.string.filter_title), tint = Color.White)
            }
            if (activeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .background(Color.White, CircleShape)
                        .padding(1.dp)
                        .background(Ink, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(activeCount.toString(), color = Color.White, fontSize = 10.sp)
                }
            }
        }
    }
}

/** Bottom sheet "Urutkan & Filter": kategori, kondisi, urutan, bisa nego, rentang harga. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    current: ProductFilter,
    categories: List<Category>,
    onApply: (ProductFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var categoryId by remember { mutableStateOf(current.categoryId) }
    var conditions by remember { mutableStateOf(current.conditions) }
    var sort by remember { mutableStateOf(current.sort) }
    var negotiable by remember { mutableStateOf(current.negotiableOnly) }
    var minPrice by remember { mutableStateOf(current.minPrice?.toString().orEmpty()) }
    var maxPrice by remember { mutableStateOf(current.maxPrice?.toString().orEmpty()) }

    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.filter_title))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FieldLabel(stringResource(R.string.filter_sort))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProductFilter.SORTS.forEach { option ->
                    LbChip(label = stringResource(sortLabel(option)), selected = sort == option, onClick = { sort = option })
                }
            }
            FieldLabel(stringResource(R.string.filter_category))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LbChip(label = stringResource(R.string.filter_all), selected = categoryId == null, onClick = { categoryId = null })
                categories.forEach { category ->
                    LbChip(label = category.name, selected = categoryId == category.id, onClick = { categoryId = category.id })
                }
            }
            FieldLabel(stringResource(R.string.filter_condition))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Labels.CONDITIONS.forEach { condition ->
                    val selected = condition in conditions
                    LbChip(
                        label = stringResource(Labels.condition(condition)),
                        selected = selected,
                        onClick = { conditions = if (selected) conditions - condition else conditions + condition },
                    )
                }
            }
            LbSwitchRow(title = stringResource(R.string.filter_negotiable), checked = negotiable, onCheckedChange = { negotiable = it })
            FieldLabel(stringResource(R.string.filter_price))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LbTextField(
                    value = minPrice,
                    onValueChange = { minPrice = Formatters.digitsOnly(it) },
                    placeholder = stringResource(R.string.filter_price_min),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                LbTextField(
                    value = maxPrice,
                    onValueChange = { maxPrice = Formatters.digitsOnly(it) },
                    placeholder = stringResource(R.string.filter_price_max),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LbButton(
                text = stringResource(R.string.filter_reset),
                onClick = onReset,
                style = LbButtonStyle.Gray,
                modifier = Modifier.weight(1f),
            )
            LbButton(
                text = stringResource(R.string.filter_apply),
                onClick = {
                    onApply(
                        ProductFilter(
                            categoryId = categoryId,
                            conditions = conditions,
                            negotiableOnly = negotiable,
                            minPrice = Formatters.parsePrice(minPrice),
                            maxPrice = Formatters.parsePrice(maxPrice),
                            sort = sort,
                        )
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun sortLabel(sort: String): Int = when (sort) {
    ProductFilter.SORT_CHEAPEST -> R.string.sort_cheapest
    ProductFilter.SORT_PRICIEST -> R.string.sort_priciest
    else -> R.string.sort_newest
}
