package com.lakubekas.app.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.core.util.toUiText
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.model.CategoryRequest
import com.lakubekas.app.data.repository.CategoryRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CategoryIcons
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.components.EmptyView
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.FieldLabel
import com.lakubekas.app.ui.components.LabeledField
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbRefreshBox
import com.lakubekas.app.ui.components.LbSwitchRow
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.StatusBadge
import com.lakubekas.app.ui.navigation.CategoryFormRoute
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InputFill
import com.lakubekas.app.ui.theme.StatusNeutralBg
import com.lakubekas.app.ui.theme.StatusNeutralInk
import com.lakubekas.app.ui.theme.StatusSuccessBg
import com.lakubekas.app.ui.theme.StatusSuccessInk
import com.lakubekas.app.ui.theme.Tile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =================================== Daftar kategori ===================================

data class CategoriesState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<Category> = emptyList(),
    val error: UiText? = null,
    val query: String = "",
)

/** Kelola kategori (REQ-CAT-02, REQ-CAT-03 aktif/nonaktif, REQ-CAT-05 cari). */
class AdminCategoriesViewModel(private val repository: CategoryRepository) : BaseViewModel() {

    private val _state = MutableStateFlow(CategoriesState())
    val state: StateFlow<CategoriesState> = _state.asStateFlow()
    private var debounce: Job? = null

    fun load(pull: Boolean = false) {
        _state.update { it.copy(isRefreshing = pull, error = null) }
        viewModelScope.launch {
            when (val result = repository.list(_state.value.query)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, isRefreshing = false, items = result.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, isRefreshing = false, error = result.message) }
            }
        }
    }

    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        debounce?.cancel()
        debounce = viewModelScope.launch {
            delay(350)
            load()
        }
    }

    /** Aktif/nonaktifkan langsung dari daftar. */
    fun toggleActive(category: Category) {
        viewModelScope.launch {
            val request = CategoryRequest(category.name, category.icon, category.description.orEmpty(), !category.isActive)
            when (val result = repository.save(category.id, request)) {
                is ApiResult.Success -> {
                    _state.update { s -> s.copy(items = s.items.map { if (it.id == category.id) result.data else it }) }
                    showMessage(result.messageOr(UiText.Res(R.string.category_saved)))
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { AdminCategoriesViewModel(container().categoryRepository) } }
    }
}

@Composable
fun AdminCategoriesScreen(
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: AdminCategoriesViewModel = viewModel(factory = AdminCategoriesViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_admin_categories)) {
            IconButton(onClick = onAdd) { Icon(Icons.Outlined.Add, stringResource(R.string.category_add), tint = Ink) }
        }
        SearchField(
            value = state.query,
            onValueChange = viewModel::onQuery,
            placeholder = stringResource(R.string.category_search),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        LbRefreshBox(isRefreshing = state.isRefreshing, onRefresh = { viewModel.load(pull = true) }, modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
                state.items.isEmpty() -> EmptyView(
                    icon = Icons.Outlined.Category,
                    title = stringResource(R.string.category_empty_title),
                    message = stringResource(R.string.category_empty_message),
                )
                else -> LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
                    items(state.items, key = { it.id }) { category ->
                        LbCard(onClick = { onEdit(category.id) }, modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(Tile, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(CategoryIcons.of(category.icon), contentDescription = null, tint = Ink) }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(category.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = stringResource(R.string.category_product_count, category.productCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                }
                                if (category.isActive) {
                                    StatusBadge(stringResource(R.string.category_active), StatusSuccessBg, StatusSuccessInk)
                                } else {
                                    StatusBadge(stringResource(R.string.category_inactive), StatusNeutralBg, StatusNeutralInk)
                                }
                            }
                            LbSwitchRow(
                                title = stringResource(R.string.category_active_switch),
                                checked = category.isActive,
                                onCheckedChange = { viewModel.toggleActive(category) },
                            )
                        }
                    }
                }
            }
        }
    }
}

// =================================== Form kategori ===================================

data class CategoryFormState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: UiText? = null,
    val name: String = "",
    val icon: String = "category",
    val description: String = "",
    val isActive: Boolean = true,
    val productCount: Int = 0,
    val errors: Map<String, UiText> = emptyMap(),
    val isSaving: Boolean = false,
    val showDelete: Boolean = false,
    val deleteError: UiText? = null,
)

/** Tambah / ubah / hapus kategori (REQ-CAT-01, 03, 04). */
class CategoryFormViewModel(
    private val repository: CategoryRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val categoryId = savedStateHandle.toRoute<CategoryFormRoute>().id
    private val _state = MutableStateFlow(CategoryFormState(isEdit = categoryId > 0, isLoading = categoryId > 0))
    val state: StateFlow<CategoryFormState> = _state.asStateFlow()

    init {
        if (categoryId > 0) load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.detail(categoryId)) {
                is ApiResult.Success -> result.data.let { c ->
                    _state.update {
                        it.copy(
                            isLoading = false, name = c.name, icon = c.icon, description = c.description.orEmpty(),
                            isActive = c.isActive, productCount = c.productCount,
                        )
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, loadError = result.message) }
            }
        }
    }

    fun onName(v: String) = _state.update { it.copy(name = v.take(30), errors = it.errors - "name") }
    fun onIcon(v: String) = _state.update { it.copy(icon = v, errors = it.errors - "icon") }
    fun onDescription(v: String) = _state.update { it.copy(description = v.take(160)) }
    fun onActive(v: Boolean) = _state.update { it.copy(isActive = v) }
    fun showDelete(show: Boolean) = _state.update { it.copy(showDelete = show, deleteError = null) }

    fun save() {
        val s = _state.value
        if (s.isSaving) return
        Validators.categoryName(s.name).toUiText()?.let { error ->
            _state.update { it.copy(errors = mapOf("name" to error)) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val request = CategoryRequest(s.name.trim(), s.icon, s.description.trim(), s.isActive)
            when (val result = repository.save(categoryId.takeIf { it > 0 }, request)) {
                is ApiResult.Success -> send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.category_saved))))
                is ApiResult.Error -> {
                    _state.update { it.copy(errors = result.fieldErrors.mapValues { (_, v) -> UiText.Raw(v) }) }
                    showMessage(result.message)
                }
            }
            _state.update { it.copy(isSaving = false) }
        }
    }

    /** Kategori yang masih dipakai barang ditolak server; Admin disarankan menonaktifkannya. */
    fun delete() {
        _state.update { it.copy(isSaving = true, deleteError = null) }
        viewModelScope.launch {
            when (val result = repository.delete(categoryId)) {
                is ApiResult.Success -> send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.category_deleted))))
                is ApiResult.Error -> _state.update { it.copy(deleteError = result.message) }
            }
            _state.update { it.copy(isSaving = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { CategoryFormViewModel(container().categoryRepository, createSavedStateHandle()) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryFormScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: CategoryFormViewModel = viewModel(factory = CategoryFormViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEvents(viewModel.events, onShowMessage, onFinish = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(if (state.isEdit) R.string.category_edit else R.string.category_add), onBack = onBack) {
            if (state.isEdit) {
                IconButton(onClick = { viewModel.showDelete(true) }) {
                    Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete), tint = Danger)
                }
            }
        }
        when {
            state.isLoading -> LoadingView()
            state.loadError != null -> ErrorView(message = state.loadError?.asString().orEmpty(), onRetry = viewModel::load)
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LabeledField(
                    label = stringResource(R.string.category_name),
                    value = state.name,
                    onValueChange = viewModel::onName,
                    placeholder = stringResource(R.string.category_name_placeholder),
                    error = state.errors["name"]?.asString(),
                    supporting = stringResource(R.string.form_counter, state.name.length, 30),
                )
                FieldLabel(stringResource(R.string.category_icon))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryIcons.options.forEach { (key, vector) ->
                        val selected = key == state.icon
                        Surface(
                            onClick = { viewModel.onIcon(key) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) Ink else InputFill,
                            border = if (selected) null else BorderStroke(1.dp, DividerColor),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(vector, contentDescription = key, tint = if (selected) Color.White else Ink)
                            }
                        }
                    }
                }
                state.errors["icon"]?.let { Text(it.asString(), color = Danger, style = MaterialTheme.typography.bodySmall) }
                LabeledField(
                    label = stringResource(R.string.category_description),
                    value = state.description,
                    onValueChange = viewModel::onDescription,
                    placeholder = stringResource(R.string.category_description_placeholder),
                    singleLine = false,
                    minLines = 2,
                    supporting = stringResource(R.string.form_counter, state.description.length, 160),
                )
                LbSwitchRow(
                    title = stringResource(R.string.category_active_switch),
                    subtitle = stringResource(R.string.category_active_hint),
                    checked = state.isActive,
                    onCheckedChange = viewModel::onActive,
                )
                if (state.isEdit) {
                    Text(
                        stringResource(R.string.category_product_count, state.productCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
                LbButton(
                    text = stringResource(R.string.action_save),
                    onClick = viewModel::save,
                    loading = state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (state.showDelete) {
        LbConfirmSheet(
            title = stringResource(R.string.category_delete_title),
            message = state.deleteError?.asString() ?: stringResource(R.string.category_delete_message, state.name),
            confirmText = stringResource(R.string.category_delete_yes),
            loading = state.isSaving,
            onConfirm = viewModel::delete,
            onDismiss = { viewModel.showDelete(false) },
        )
    }
}
