package com.lakubekas.app.ui.seller

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.ProductFilter
import com.lakubekas.app.data.model.ProductSummary
import com.lakubekas.app.data.model.PublicProfile
import com.lakubekas.app.data.model.Review
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.data.repository.ReviewRepository
import com.lakubekas.app.data.repository.UserRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.UserStatusBadge
import com.lakubekas.app.ui.components.ChipRow
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.LbTabs
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.RatingSummary
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.home.ProductGrid
import com.lakubekas.app.ui.home.fullWidth
import com.lakubekas.app.ui.navigation.SellerProfileRoute
import com.lakubekas.app.ui.review.ReviewItem
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SellerProfileState(
    val isLoading: Boolean = true,
    val profile: PublicProfile? = null,
    val error: UiText? = null,
    val tab: Int = 0,
    val ratingFilter: Int? = null,
    val reviewQuery: String = "",
)

/** Profil publik penjual: info, rating, iklan aktif, ulasan dengan filter bintang & cari (REQ-PRF-08, REQ-REV-05). */
class SellerProfileViewModel(
    private val userRepository: UserRepository,
    productRepository: ProductRepository,
    reviewRepository: ReviewRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val sellerId = savedStateHandle.toRoute<SellerProfileRoute>().id
    private val _state = MutableStateFlow(SellerProfileState())
    val state: StateFlow<SellerProfileState> = _state.asStateFlow()

    private val products = PagedList(viewModelScope, ::showMessage) { page ->
        productRepository.search(ProductFilter(), page, sellerId = sellerId)
    }
    val productsState: StateFlow<PagedState<ProductSummary>> = products.state

    private val reviews = PagedList(viewModelScope, ::showMessage) { page ->
        reviewRepository.forSeller(sellerId, _state.value.ratingFilter, _state.value.reviewQuery, page)
    }
    val reviewsState: StateFlow<PagedState<Review>> = reviews.state
    private var debounce: Job? = null

    init {
        load()
        products.refresh()
        reviews.refresh()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = userRepository.publicProfile(sellerId)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, profile = result.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = result.message) }
            }
        }
    }

    fun selectTab(index: Int) = _state.update { it.copy(tab = index) }

    fun onRatingFilter(rating: Int?) {
        _state.update { it.copy(ratingFilter = rating) }
        reviews.reload()
    }

    fun onReviewQuery(value: String) {
        _state.update { it.copy(reviewQuery = value) }
        debounce?.cancel()
        debounce = viewModelScope.launch {
            delay(400)
            reviews.reload()
        }
    }

    fun refreshProducts() = products.refresh(pullToRefresh = true)
    fun retryProducts() = products.reload()
    fun loadMoreProducts() = products.loadMore()
    fun refreshReviews() = reviews.refresh(pullToRefresh = true)
    fun loadMoreReviews() = reviews.loadMore()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                SellerProfileViewModel(c.userRepository, c.productRepository, c.reviewRepository, createSavedStateHandle())
            }
        }
    }
}

@Composable
fun SellerProfileScreen(
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: SellerProfileViewModel = viewModel(factory = SellerProfileViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val products by viewModel.productsState.collectAsStateWithLifecycle()
    val reviews by viewModel.reviewsState.collectAsStateWithLifecycle()
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_seller_profile), onBack = onBack)
        val profile = state.profile
        when {
            state.isLoading && profile == null -> LoadingView()
            profile == null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = viewModel::load)
            else -> {
                val header: @Composable () -> Unit = {
                    SellerHeader(profile = profile, tab = state.tab, onTab = viewModel::selectTab)
                }
                if (state.tab == 0) {
                    ProductGrid(
                        state = products,
                        onOpenProduct = onOpenProduct,
                        onToggleFavorite = null,
                        onRetry = viewModel::retryProducts,
                        onLoadMore = viewModel::loadMoreProducts,
                        emptyTitle = stringResource(R.string.seller_no_products),
                        emptyMessage = stringResource(R.string.seller_no_products_message),
                    ) { fullWidth { header() } }
                } else {
                    PagedColumn(
                        state = reviews,
                        onRefresh = viewModel::refreshReviews,
                        onLoadMore = viewModel::loadMoreReviews,
                        emptyIcon = Icons.Outlined.RateReview,
                        emptyTitle = stringResource(R.string.reviews_empty_title),
                        emptyMessage = stringResource(R.string.reviews_empty_message),
                        key = { it.id },
                        header = {
                            item { header() }
                            item {
                                ReviewFilters(
                                    rating = state.ratingFilter,
                                    query = state.reviewQuery,
                                    onRating = viewModel::onRatingFilter,
                                    onQuery = viewModel::onReviewQuery,
                                )
                            }
                        },
                    ) { review -> ReviewItem(review = review, showProduct = true) }
                }
            }
        }
    }
}

@Composable
private fun SellerHeader(profile: PublicProfile, tab: Int, onTab: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        UserAvatar(name = profile.name, avatarUrl = profile.avatarUrl, size = 96.dp)
        Text(profile.name, style = MaterialTheme.typography.titleLarge)
        if (profile.status == "suspended") UserStatusBadge(profile.status)
        Text(
            text = stringResource(R.string.detail_seller_meta, profile.city ?: "-", DateFormats.monthYear(profile.createdAt)),
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
        )
        profile.bio?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            RatingSummary(average = Formatters.rating(profile.ratingAvg), count = profile.ratingCount)
            Text(stringResource(R.string.detail_seller_sold, profile.soldCount), style = MaterialTheme.typography.labelMedium)
            Text(stringResource(R.string.seller_active_count, profile.activeProductCount), style = MaterialTheme.typography.labelMedium)
        }
        HorizontalDivider(color = DividerColor)
        LbTabs(
            tabs = listOf(stringResource(R.string.seller_tab_products), stringResource(R.string.seller_tab_reviews)),
            selectedIndex = tab,
            onSelect = onTab,
        )
    }
}

/** Filter bintang dan pencarian isi komentar (REQ-REV-05). */
@Composable
fun ReviewFilters(rating: Int?, query: String, onRating: (Int?) -> Unit, onQuery: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        SearchField(value = query, onValueChange = onQuery, placeholder = stringResource(R.string.reviews_search))
        val all = stringResource(R.string.filter_all)
        ChipRow(
            options = listOf("0" to all) + (5 downTo 1).map { it.toString() to stringResource(R.string.rating_star_n, it) },
            selected = (rating ?: 0).toString(),
            onSelect = { key -> onRating(key.toInt().takeIf { it > 0 }) },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        )
    }
}
