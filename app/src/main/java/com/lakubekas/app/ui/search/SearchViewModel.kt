package com.lakubekas.app.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.model.ProductFilter
import com.lakubekas.app.data.model.ProductSummary
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.data.repository.CategoryRepository
import com.lakubekas.app.data.repository.FavoriteRepository
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.navigation.SearchRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pencarian, filter, dan urutan barang (REQ-SRC-02..04). */
class SearchViewModel(
    authRepository: AuthRepository,
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val favoriteRepository: FavoriteRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val route = savedStateHandle.toRoute<SearchRoute>()

    val isGuest: StateFlow<Boolean> = authRepository.session
        .map { it == null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _filter = MutableStateFlow(ProductFilter(categoryId = route.categoryId.takeIf { it > 0 }))
    val filter: StateFlow<ProductFilter> = _filter.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val products = PagedList(viewModelScope, ::showMessage) { page -> productRepository.search(_filter.value, page) }
    val productsState: StateFlow<PagedState<ProductSummary>> = products.state

    private var debounceJob: Job? = null

    init {
        products.refresh()
        viewModelScope.launch {
            val result = categoryRepository.list()
            if (result is ApiResult.Success) _categories.value = result.data
        }
    }

    /** Pencarian dijalankan setelah jeda 500 ms sejak ketikan terakhir (SRS 3.6). */
    fun onQueryChange(query: String) {
        _filter.update { it.copy(query = query) }
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            products.reload()
        }
    }

    /** Tombol "Terapkan" pada bottom sheet Urutkan & Filter. */
    fun applyFilter(newFilter: ProductFilter) {
        _filter.value = newFilter.copy(query = _filter.value.query)
        products.reload()
    }

    /** Tombol "Reset": hapus semua filter, kata kunci tetap. */
    fun resetFilter() {
        _filter.value = ProductFilter(query = _filter.value.query)
        products.reload()
    }

    fun refresh() = products.refresh(pullToRefresh = true)
    fun retry() = products.reload()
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
        private const val SEARCH_DEBOUNCE_MS = 500L

        val Factory = viewModelFactory {
            initializer {
                val c = container()
                SearchViewModel(c.authRepository, c.productRepository, c.categoryRepository, c.favoriteRepository, createSavedStateHandle())
            }
        }
    }
}
