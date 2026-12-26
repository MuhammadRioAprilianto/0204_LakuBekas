package com.lakubekas.app.ui.common

import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.Page
import com.lakubekas.app.core.util.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State daftar berpagination: Loading, Sukses, Kosong, Error (SRS 4.1) + infinite scroll. */
data class PagedState<T>(
    val items: List<T> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: UiText? = null,
    val page: Int = 0,
    val total: Int = 0,
    val endReached: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
}

/**
 * Pembantu ViewModel untuk daftar berpagination (page & limit, SRS 4.4).
 * ViewModel cukup memberikan fungsi [fetch] untuk halaman ke-n.
 *
 * @param onError dipanggil bila gagal saat daftar sudah berisi (ditampilkan sebagai Snackbar)
 */
class PagedList<T>(
    private val scope: CoroutineScope,
    private val onError: (UiText) -> Unit = {},
    private val fetch: suspend (page: Int) -> ApiResult<Page<T>>,
) {
    private val _state = MutableStateFlow(PagedState<T>())
    val state: StateFlow<PagedState<T>> = _state.asStateFlow()
    private var job: Job? = null

    /** Muat ulang dari halaman 1. Loading penuh hanya ditampilkan bila daftar masih kosong. */
    fun refresh(pullToRefresh: Boolean = false) {
        job?.cancel()
        job = scope.launch {
            _state.update {
                it.copy(
                    isLoading = it.items.isEmpty() && !pullToRefresh,
                    isRefreshing = pullToRefresh,
                    error = null,
                )
            }
            when (val result = fetch(1)) {
                is ApiResult.Success -> _state.value = PagedState(
                    items = result.data.items,
                    isLoading = false,
                    page = 1,
                    total = result.data.total,
                    endReached = result.data.endReached,
                )
                is ApiResult.Error -> {
                    val hadItems = _state.value.items.isNotEmpty()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (hadItems) null else result.message,
                        )
                    }
                    if (hadItems) onError(result.message)
                }
            }
        }
    }

    /** Kosongkan lalu muat ulang dengan indikator Loading penuh (misalnya filter berubah). */
    fun reload() {
        job?.cancel()
        _state.value = PagedState()
        refresh()
    }

    /** Sudah pernah dimuat (berhasil atau gagal)? */
    val isLoaded: Boolean get() = _state.value.page > 0

    /** Muat halaman berikutnya saat item terakhir terlihat (infinite scroll). */
    fun loadMore() {
        val current = _state.value
        if (current.isLoading || current.isRefreshing || current.isLoadingMore || current.endReached) return
        if (job?.isActive == true) return
        job = scope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            when (val result = fetch(current.page + 1)) {
                is ApiResult.Success -> _state.update {
                    it.copy(
                        items = it.items + result.data.items,
                        page = current.page + 1,
                        total = result.data.total,
                        endReached = result.data.endReached,
                        isLoadingMore = false,
                    )
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoadingMore = false) }
                    onError(result.message)
                }
            }
        }
    }

    /** Mengubah item secara lokal setelah aksi berhasil (misalnya favorit dihapus) tanpa memuat ulang. */
    fun updateItems(transform: (List<T>) -> List<T>) {
        _state.update {
            val updated = transform(it.items)
            it.copy(items = updated, total = (it.total - (it.items.size - updated.size)).coerceAtLeast(updated.size))
        }
    }
}
