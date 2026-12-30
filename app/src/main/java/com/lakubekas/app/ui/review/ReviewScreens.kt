package com.lakubekas.app.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.Review
import com.lakubekas.app.data.model.Transaction
import com.lakubekas.app.data.repository.ReviewRepository
import com.lakubekas.app.data.repository.TransactionRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.LabeledField
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.RatingInput
import com.lakubekas.app.ui.components.RatingStars
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.navigation.ReviewFormRoute
import com.lakubekas.app.ui.seller.ReviewFilters
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Satu ulasan (dipakai di profil penjual dan Ulasan Saya). */
@Composable
fun ReviewItem(
    review: Review,
    showProduct: Boolean,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    LbCard(modifier = modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UserAvatar(name = review.reviewer.name, avatarUrl = review.reviewer.avatarUrl, size = 36.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(review.reviewer.name, style = MaterialTheme.typography.titleSmall)
                Text(DateFormats.date(review.createdAt), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            RatingStars(review.rating)
        }
        review.comment?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (showProduct) {
            Text(
                text = stringResource(R.string.review_for_product, review.product.title),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
            )
        }
        if (onEdit != null || onDelete != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (review.canEdit) R.string.review_editable else R.string.review_locked),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (onEdit != null && review.canEdit) {
                    IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, stringResource(R.string.action_edit), tint = Ink) }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete), tint = Danger) }
                }
            }
        }
    }
}

// =================================== Form ulasan ===================================

data class ReviewFormState(
    val isLoading: Boolean = true,
    val transaction: Transaction? = null,
    val loadError: UiText? = null,
    val rating: Int = 0,
    val comment: String = "",
    val ratingError: UiText? = null,
    val isSaving: Boolean = false,
    val showDelete: Boolean = false,
) {
    val reviewId: Int? get() = transaction?.review?.id
    val canEdit: Boolean get() = transaction?.review?.canEdit ?: true
}

/** Form ulasan dari transaksi Selesai: buat, ubah ≤ 7 hari, hapus (REQ-REV-01, 03, 04). */
class ReviewFormViewModel(
    private val transactionRepository: TransactionRepository,
    private val reviewRepository: ReviewRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val trxId = savedStateHandle.toRoute<ReviewFormRoute>().transactionId
    private val _state = MutableStateFlow(ReviewFormState())
    val state: StateFlow<ReviewFormState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = transactionRepository.detail(trxId)) {
                is ApiResult.Success -> _state.update {
                    val review = result.data.review
                    it.copy(isLoading = false, transaction = result.data, rating = review?.rating ?: 0, comment = review?.comment.orEmpty())
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, loadError = result.message) }
            }
        }
    }

    fun onRating(value: Int) = _state.update { it.copy(rating = value, ratingError = null) }
    fun onComment(value: String) = _state.update { it.copy(comment = value.take(500)) }
    fun showDelete(show: Boolean) = _state.update { it.copy(showDelete = show) }

    fun save() {
        val s = _state.value
        if (s.isSaving || !s.canEdit) return
        Validators.rating(s.rating)?.let {
            _state.update { st -> st.copy(ratingError = UiText.Res(it)) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val reviewId = s.reviewId
            val result = if (reviewId == null) reviewRepository.create(trxId, s.rating, s.comment)
            else reviewRepository.update(reviewId, s.rating, s.comment)
            when (result) {
                is ApiResult.Success -> send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.review_saved))))
                is ApiResult.Error -> showMessage(result.message)
            }
            _state.update { it.copy(isSaving = false) }
        }
    }

    fun delete() {
        val reviewId = _state.value.reviewId ?: return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = reviewRepository.delete(reviewId)) {
                is ApiResult.Success -> send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.review_deleted))))
                is ApiResult.Error -> showMessage(result.message)
            }
            _state.update { it.copy(isSaving = false, showDelete = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                ReviewFormViewModel(c.transactionRepository, c.reviewRepository, createSavedStateHandle())
            }
        }
    }
}

@Composable
fun ReviewFormScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ReviewFormViewModel = viewModel(factory = ReviewFormViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEvents(viewModel.events, onShowMessage, onFinish = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(
            title = stringResource(if (state.reviewId == null) R.string.title_review_new else R.string.title_review_edit),
            onBack = onBack,
        ) {
            if (state.reviewId != null) {
                IconButton(onClick = { viewModel.showDelete(true) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete), tint = Danger)
                }
            }
        }
        val trx = state.transaction
        when {
            state.isLoading -> LoadingView()
            trx == null -> ErrorView(message = state.loadError?.asString().orEmpty(), onRetry = viewModel::load)
            else -> Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LbCard {
                    ProductMiniRow(
                        title = trx.product.title,
                        thumbnailUrl = trx.product.thumbnailUrl,
                        subtitle = stringResource(R.string.offers_seller_label, trx.counterpart.name),
                    )
                }
                Text(stringResource(R.string.review_question), style = MaterialTheme.typography.titleMedium)
                RatingInput(rating = state.rating, onChange = viewModel::onRating)
                state.ratingError?.let { Text(it.asString(), color = Danger, style = MaterialTheme.typography.bodySmall) }
                LabeledField(
                    label = stringResource(R.string.review_comment),
                    value = state.comment,
                    onValueChange = viewModel::onComment,
                    placeholder = stringResource(R.string.review_comment_placeholder),
                    singleLine = false,
                    minLines = 4,
                    supporting = stringResource(R.string.form_counter, state.comment.length, 500),
                )
                if (!state.canEdit) {
                    Text(stringResource(R.string.review_locked), color = InkSecondary, style = MaterialTheme.typography.bodySmall)
                }
                LbButton(
                    text = stringResource(R.string.review_send),
                    onClick = viewModel::save,
                    loading = state.isSaving,
                    enabled = state.canEdit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (state.showDelete) {
        LbConfirmSheet(
            title = stringResource(R.string.review_delete_title),
            message = stringResource(R.string.review_delete_message),
            confirmText = stringResource(R.string.review_delete_yes),
            loading = state.isSaving,
            onConfirm = viewModel::delete,
            onDismiss = { viewModel.showDelete(false) },
        )
    }
}

// =================================== Ulasan Saya ===================================

/** "Ulasan Saya": filter bintang, cari komentar, ubah, hapus (REQ-REV-02..05). */
class MyReviewsViewModel(private val repository: ReviewRepository) : BaseViewModel() {

    private val _rating = MutableStateFlow<Int?>(null)
    val rating: StateFlow<Int?> = _rating.asStateFlow()
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _deleting = MutableStateFlow<Review?>(null)
    val deleting: StateFlow<Review?> = _deleting.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page -> repository.mine(_rating.value, _query.value, page) }
    val listState: StateFlow<PagedState<Review>> = list.state
    private var debounce: Job? = null

    fun onResume() = list.refresh()

    fun onRating(value: Int?) {
        _rating.value = value
        list.reload()
    }

    fun onQuery(value: String) {
        _query.value = value
        debounce?.cancel()
        debounce = viewModelScope.launch {
            delay(400)
            list.reload()
        }
    }

    fun askDelete(review: Review?) {
        _deleting.value = review
    }

    fun confirmDelete() {
        val review = _deleting.value ?: return
        viewModelScope.launch {
            when (val result = repository.delete(review.id)) {
                is ApiResult.Success -> {
                    list.updateItems { items -> items.filterNot { it.id == review.id } }
                    showMessage(result.messageOr(UiText.Res(R.string.review_deleted)))
                }
                is ApiResult.Error -> showMessage(result.message)
            }
            _deleting.value = null
        }
    }

    fun refresh() = list.refresh(pullToRefresh = true)
    fun loadMore() = list.loadMore()

    companion object {
        val Factory = viewModelFactory { initializer { MyReviewsViewModel(container().reviewRepository) } }
    }
}

@Composable
fun MyReviewsScreen(
    onBack: () -> Unit,
    onEdit: (transactionId: Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: MyReviewsViewModel = viewModel(factory = MyReviewsViewModel.Factory),
) {
    val rating by viewModel.rating.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()
    val deleting by viewModel.deleting.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_my_reviews), onBack = onBack)
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.RateReview,
            emptyTitle = stringResource(R.string.reviews_empty_title),
            emptyMessage = stringResource(R.string.my_reviews_empty_message),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            header = { item { ReviewFilters(rating = rating, query = query, onRating = viewModel::onRating, onQuery = viewModel::onQuery) } },
            modifier = Modifier.weight(1f),
        ) { review ->
            ReviewItem(
                review = review,
                showProduct = true,
                onEdit = { onEdit(review.transactionId) },
                onDelete = { viewModel.askDelete(review) },
            )
        }
    }

    deleting?.let {
        LbConfirmSheet(
            title = stringResource(R.string.review_delete_title),
            message = stringResource(R.string.review_delete_message),
            confirmText = stringResource(R.string.review_delete_yes),
            onConfirm = viewModel::confirmDelete,
            onDismiss = { viewModel.askDelete(null) },
        )
    }
}
