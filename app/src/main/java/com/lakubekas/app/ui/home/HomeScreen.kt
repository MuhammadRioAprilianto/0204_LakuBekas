package com.lakubekas.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.model.ProductSummary
import com.lakubekas.app.ui.common.CategoryIcons
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.components.BadgedIconButton
import com.lakubekas.app.ui.components.EmptyView
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbRefreshBox
import com.lakubekas.app.ui.components.LoadingMoreIndicator
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.ProductCard
import com.lakubekas.app.ui.components.SectionHeader
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InkTertiary
import com.lakubekas.app.ui.theme.InputFill
import com.lakubekas.app.ui.theme.Tile

@Composable
fun HomeScreen(
    onOpenSearch: (categoryId: Int) -> Unit,
    onOpenProduct: (Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenLogin: () -> Unit,
    onRequireLogin: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val unread by viewModel.unreadCount.collectAsStateWithLifecycle()
    val products by viewModel.productsState.collectAsStateWithLifecycle()
    val isGuest = user == null
    val name = user?.name ?: stringResource(R.string.home_guest_name)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    LbRefreshBox(isRefreshing = products.isRefreshing, onRefresh = { viewModel.refresh() }) {
        ProductGrid(
            state = products,
            onOpenProduct = onOpenProduct,
            onToggleFavorite = { product -> if (isGuest) onRequireLogin() else viewModel.toggleFavorite(product) },
            onRetry = { viewModel.refresh(pullToRefresh = false) },
            onLoadMore = viewModel::loadMore,
            emptyTitle = stringResource(R.string.home_empty_title),
            emptyMessage = stringResource(R.string.home_empty_message),
        ) {
            fullWidth {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                    // Header: avatar, sapaan, notifikasi, favorit
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UserAvatar(name = name, avatarUrl = user?.avatarUrl)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(if (isGuest) R.string.home_greeting_guest else R.string.home_greeting_member),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                            )
                            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        BadgedIconButton(
                            icon = Icons.Outlined.Notifications,
                            contentDescription = stringResource(R.string.action_notifications),
                            count = unread,
                            onClick = { if (isGuest) onRequireLogin() else onOpenNotifications() },
                        )
                        IconButton(onClick = { if (isGuest) onRequireLogin() else onOpenFavorites() }) {
                            Icon(Icons.Outlined.FavoriteBorder, contentDescription = stringResource(R.string.action_favorites), tint = Ink)
                        }
                    }

                    // Kolom cari (membuka halaman Cari)
                    Surface(
                        onClick = { onOpenSearch(0) },
                        shape = RoundedCornerShape(14.dp),
                        color = InputFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.home_search_placeholder),
                                color = InkTertiary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
                        }
                    }

                    if (isGuest) {
                        Surface(shape = RoundedCornerShape(24.dp), color = Color.White, border = BorderStroke(1.5.dp, DividerColor)) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_guest_banner),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                LbButton(text = stringResource(R.string.login_button), onClick = onOpenLogin)
                            }
                        }
                    }

                    if (categories.isNotEmpty()) {
                        SectionHeader(title = stringResource(R.string.home_categories))
                        CategoryRow(categories = categories, onClick = { onOpenSearch(it.id) })
                    }
                    SectionHeader(
                        title = stringResource(R.string.home_latest),
                        actionText = stringResource(R.string.action_see_all),
                        onAction = { onOpenSearch(0) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(categories: List<Category>, onClick: (Category) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(categories, key = { it.id }) { category ->
            Column(
                modifier = Modifier
                    .width(76.dp)
                    .clickable { onClick(category) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(Tile, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(CategoryIcons.of(category.icon), contentDescription = null, tint = Ink)
                }
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Item yang memenuhi lebar grid (header, state kosong/error). */
fun LazyGridScope.fullWidth(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

/**
 * Grid 2 kolom barang (REQ-SRC-04) dengan infinite scroll, dipakai Beranda, Cari, dan profil penjual.
 * [header] tampil di atas grid dalam state apa pun.
 */
@Composable
fun ProductGrid(
    state: PagedState<ProductSummary>,
    onOpenProduct: (Int) -> Unit,
    onToggleFavorite: ((ProductSummary) -> Unit)?,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    emptyTitle: String,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    header: LazyGridScope.() -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        header()
        when {
            state.isLoading -> fullWidth { LoadingView(Modifier.padding(top = 40.dp)) }
            state.error != null -> fullWidth { ErrorView(message = state.error.asString(), onRetry = onRetry) }
            state.items.isEmpty() -> fullWidth {
                EmptyView(icon = Icons.Outlined.Inventory2, title = emptyTitle, message = emptyMessage)
            }
            else -> {
                itemsIndexed(state.items, key = { _, item -> item.id }) { index, product ->
                    ProductCard(
                        product = product,
                        onClick = { onOpenProduct(product.id) },
                        onToggleFavorite = onToggleFavorite?.let { toggle -> { toggle(product) } },
                    )
                    if (index == state.items.lastIndex) {
                        LaunchedEffect(state.items.size) { onLoadMore() }
                    }
                }
                if (state.isLoadingMore) fullWidth { LoadingMoreIndicator() }
            }
        }
    }
}
