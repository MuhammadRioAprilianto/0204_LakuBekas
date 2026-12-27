package com.lakubekas.app.ui.favorite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.Favorite
import com.lakubekas.app.data.repository.FavoriteRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.ProductStatusBadge
import com.lakubekas.app.ui.components.InputSheet
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoriteActionState(
    val isSaving: Boolean = false,
    val error: UiText? = null,
    val closeSignal: Int = 0,
)

/** CRUDS Favorit (REQ-FAV-02..05). */
class FavoritesViewModel(private val repository: FavoriteRepository) : BaseViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _action = MutableStateFlow(FavoriteActionState())
    val action: StateFlow<FavoriteActionState> = _action.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page -> repository.list(_query.value, page) }
    val listState: StateFlow<PagedState<Favorite>> = list.state
    private var debounce: Job? = null

    fun onResume() = list.refresh()

    fun onQueryChange(value: String) {
        _query.value = value
        debounce?.cancel()
        debounce = viewModelScope.launch {
            delay(400)
            list.reload()
        }
    }

    /** REQ-FAV-03: catatan pribadi maksimal 200 karakter. */
    fun saveNote(favorite: Favorite, note: String) {
        _action.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.updateNote(favorite.id, note)) {
                is ApiResult.Success -> {
                    list.updateItems { items -> items.map { if (it.id == favorite.id) result.data else it } }
                    _action.update { FavoriteActionState(closeSignal = it.closeSignal + 1) }
                    showMessage(result.messageOr(UiText.Res(R.string.favorite_note_saved)))
                }
                is ApiResult.Error -> _action.update { it.copy(isSaving = false, error = result.message) }
            }
        }
    }

    /** REQ-FAV-04 */
    fun remove(favorite: Favorite) {
        viewModelScope.launch {
            when (val result = repository.remove(favorite.id)) {
                is ApiResult.Success -> {
                    list.updateItems { items -> items.filterNot { it.id == favorite.id } }
                    showMessage(result.messageOr(UiText.Res(R.string.favorite_removed)))
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    fun refresh() = list.refresh(pullToRefresh = true)
    fun loadMore() = list.loadMore()

    companion object {
        val Factory = viewModelFactory { initializer { FavoritesViewModel(container().favoriteRepository) } }
    }
}

@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: FavoritesViewModel = viewModel(factory = FavoritesViewModel.Factory),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val list by viewModel.listState.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)
    androidx.compose.runtime.LaunchedEffect(action.closeSignal) { editing = null }

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_favorites), onBack = onBack)
        SearchField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            placeholder = stringResource(R.string.favorites_search),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.FavoriteBorder,
            emptyTitle = stringResource(R.string.favorites_empty_title),
            emptyMessage = stringResource(R.string.favorites_empty_message),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f),
        ) { favorite ->
            FavoriteItem(
                favorite = favorite,
                onOpen = { onOpenProduct(favorite.product.id) },
                onEditNote = { editing = favorite.id },
                onRemove = { viewModel.remove(favorite) },
            )
        }
    }

    val target = list.items.firstOrNull { it.id == editing }
    if (target != null) {
        InputSheet(
            title = stringResource(R.string.favorite_note_title),
            message = target.product.title,
            confirmText = stringResource(R.string.action_save),
            placeholder = stringResource(R.string.favorite_note_placeholder),
            initialValue = target.note.orEmpty(),
            loading = action.isSaving,
            serverError = action.error?.asString(),
            validate = { value -> Validators.maxLength(value, 200)?.let { stringResource(it) } },
            transform = { it.take(200) },
            onConfirm = { viewModel.saveNote(target, it) },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun FavoriteItem(favorite: Favorite, onOpen: () -> Unit, onEditNote: () -> Unit, onRemove: () -> Unit) {
    val product = favorite.product
    LbCard(onClick = onOpen, modifier = Modifier.padding(vertical = 6.dp)) {
        ProductMiniRow(
            title = product.title,
            thumbnailUrl = product.thumbnailUrl,
            subtitle = Formatters.rupiah(product.price) + " · " + product.cityName,
            trailing = {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Favorite, contentDescription = stringResource(R.string.action_unfavorite), tint = Ink)
                }
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProductStatusBadge(product.status)
            Text(
                text = favorite.note?.takeIf { it.isNotBlank() } ?: stringResource(R.string.favorite_no_note),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onEditNote) {
                Icon(Icons.Outlined.EditNote, contentDescription = null, tint = Ink)
                Text(stringResource(R.string.favorite_edit_note), color = Ink, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
