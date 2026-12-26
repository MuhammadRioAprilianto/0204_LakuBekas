package com.lakubekas.app.ui.home

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.model.ProductFilter
import com.lakubekas.app.data.model.ProductSummary
import com.lakubekas.app.data.model.User
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.data.repository.CategoryRepository
import com.lakubekas.app.data.repository.FavoriteRepository
import com.lakubekas.app.data.repository.NotificationRepository
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Beranda (SRS 3.6): kategori, barang Aktif terbaru dengan infinite scroll (REQ-SRC-01),
 * dan badge notifikasi belum dibaca (REQ-NTF-02).
 */
class HomeViewModel(
    private val authRepository: AuthRepository,
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val favoriteRepository: FavoriteRepository,
    private val notificationRepository: NotificationRepository,
) : BaseViewModel() {

    val user: StateFlow<User?> = authRepository.session
        .map { it?.user }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private val products = PagedList(viewModelScope, ::showMessage) { page ->
        productRepository.search(ProductFilter(), page)
    }
    val productsState: StateFlow<PagedState<ProductSummary>> = products.state

    /**
     * Dipanggil setiap layar tampil. Daftar barang dimuat sekali (posisi scroll tetap saat kembali dari detail);
     * badge notifikasi selalu diperbarui (REQ-NTF-02).
     */
    fun onResume() {
        if (!products.isLoaded) refresh(pullToRefresh = false) else refreshUnread()
    }

    fun refresh(pullToRefresh: Boolean = true) {
        products.refresh(pullToRefresh)
        viewModelScope.launch {
            val result = categoryRepository.list()
            if (result is ApiResult.Success) _categories.value = result.data
        }
        refreshUnread()
    }

    private fun refreshUnread() {
        viewModelScope.launch {
            // Sesi dibaca langsung dari DataStore agar Guest tidak memanggil endpoint yang butuh login
            if (authRepository.session.first() != null) {
                val result = notificationRepository.unreadCount()
                if (result is ApiResult.Success) _unreadCount.value = result.data
            } else {
                _unreadCount.value = 0
            }
        }
    }

    fun loadMore() = products.loadMore()

    fun toggleFavorite(product: ProductSummary) {
        viewModelScope.launch {
            when (val result = favoriteRepository.toggle(product.id, product.favoriteId)) {
                is ApiResult.Success -> products.updateItems { items ->
                    items.map { if (it.id == product.id) it.copy(favoriteId = result.data) else it }
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                HomeViewModel(c.authRepository, c.productRepository, c.categoryRepository, c.favoriteRepository, c.notificationRepository)
            }
        }
    }
}
