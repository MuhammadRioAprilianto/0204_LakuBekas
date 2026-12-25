package com.lakubekas.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.theme.Ink

/** Pull-to-refresh (dipakai untuk daftar dan thread negosiasi, REQ-OFR-08). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LbRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        content = content,
    )
}

/** Indikator kecil di bawah daftar saat halaman berikutnya dimuat. */
@Composable
fun LoadingMoreIndicator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Ink, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
    }
}

/**
 * Daftar berpagination dengan state Loading / Error / Kosong / Sukses (SRS 4.1) dan infinite scroll.
 * [header] tampil di atas daftar dalam state apa pun (misalnya kolom cari dan tab).
 */
@Composable
fun <T> PagedColumn(
    state: PagedState<T>,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    emptyIcon: ImageVector,
    emptyTitle: String,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    key: ((T) -> Any)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    header: (LazyListScope.() -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    LbRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
            header?.invoke(this)
            when {
                state.isLoading -> item { LoadingView(Modifier.padding(top = 48.dp)) }
                state.error != null -> item { ErrorView(message = state.error.asString(), onRetry = onRefresh) }
                state.items.isEmpty() -> item { EmptyView(icon = emptyIcon, title = emptyTitle, message = emptyMessage) }
                else -> {
                    itemsIndexed(state.items, key = key?.let { k -> { _: Int, value: T -> k(value) } }) { index, value ->
                        itemContent(value)
                        if (index == state.items.lastIndex) {
                            LaunchedEffect(state.items.size) { onLoadMore() }
                        }
                    }
                    if (state.isLoadingMore) item { LoadingMoreIndicator() }
                }
            }
        }
    }
}
