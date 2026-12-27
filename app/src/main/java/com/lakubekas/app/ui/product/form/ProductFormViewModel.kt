package com.lakubekas.app.ui.product.form

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.toUiText
import com.lakubekas.app.data.local.AdDraft
import com.lakubekas.app.data.local.DraftRepository
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.repository.CategoryRepository
import com.lakubekas.app.data.repository.FormPhoto
import com.lakubekas.app.data.repository.ProductInput
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductFormState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: UiText? = null,
    val title: String = "",
    val categoryId: Int? = null,
    val condition: String? = null,
    val price: String = "",
    val isNegotiable: Boolean = true,
    val description: String = "",
    val cityName: String = "",
    val photos: List<FormPhoto> = emptyList(),
    val categories: List<Category> = emptyList(),
    val errors: Map<String, UiText> = emptyMap(),
    val isSaving: Boolean = false,
    val isSavingDraft: Boolean = false,
    /** Draf yang sedang dibuka (null = belum pernah disimpan sebagai draf). */
    val draftId: String? = null,
    val drafts: List<AdDraft> = emptyList(),
    val showProhibitedNotice: Boolean = false,
    /** Iklan diblokir/dipesan/terjual tidak dapat diubah (REQ-PRD-04, REQ-PRD-09). */
    val lockedMessage: UiText? = null,
) {
    val categoryName: String? get() = categories.firstOrNull { it.id == categoryId }?.name
    val remainingPhotos: Int get() = Validators.MAX_PHOTOS - photos.size
}

/**
 * Formulir iklan (REQ-PRD-01, 02, 04) dan draf lokal (REQ-FILE-01..03).
 * Dipakai oleh tab Jual (iklan baru) dan rute ProductFormRoute (ubah iklan / lanjutkan draf).
 */
class ProductFormViewModel(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val draftRepository: DraftRepository,
    private val sessionManager: SessionManager,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    /** Argumen ProductFormRoute; untuk tab Jual (SellRoute) keduanya kosong. */
    private val productId: Int = savedStateHandle.get<Int>("productId") ?: 0
    private val initialDraftId: String? = savedStateHandle.get<String>("draftId")

    private val _state = MutableStateFlow(ProductFormState(isEdit = productId > 0, isLoading = productId > 0))
    val state: StateFlow<ProductFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val result = categoryRepository.list()
            if (result is ApiResult.Success) _state.update { it.copy(categories = result.data) }
        }
        when {
            productId > 0 -> loadProduct()
            initialDraftId != null -> loadDraft(initialDraftId)
            else -> viewModelScope.launch {
                val city = sessionManager.current()?.user?.city.orEmpty()
                val seen = sessionManager.prohibitedNoticeSeen.first()
                _state.update { it.copy(cityName = city, showProhibitedNotice = !seen) }
                refreshDrafts()
            }
        }
    }

    fun loadProduct() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = productRepository.detail(productId)) {
                is ApiResult.Success -> {
                    val p = result.data
                    val locked = when {
                        p.status == "blocked" -> UiText.Res(R.string.form_locked_blocked, listOf(p.blockReason ?: "-"))
                        p.status != "active" && p.status != "archived" -> UiText.Res(R.string.form_locked_status)
                        else -> null
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            title = p.title,
                            categoryId = p.category.id,
                            condition = p.condition,
                            price = p.price.toString(),
                            isNegotiable = p.isNegotiable,
                            description = p.description,
                            cityName = p.cityName,
                            photos = p.images.map { img -> FormPhoto.Remote(img.id, img.url) },
                            lockedMessage = locked,
                        )
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, loadError = result.message) }
            }
        }
    }

    fun refreshDrafts() {
        if (_state.value.isEdit) return
        viewModelScope.launch {
            val result = draftRepository.list()
            if (result is ApiResult.Success) _state.update { it.copy(drafts = result.data) }
        }
    }

    /** REQ-FILE-02: memuat draf ke formulir beserta fotonya. */
    fun loadDraft(id: String) {
        viewModelScope.launch {
            when (val result = draftRepository.get(id)) {
                is ApiResult.Success -> {
                    val d = result.data
                    _state.update {
                        it.copy(
                            draftId = d.id,
                            title = d.title,
                            categoryId = d.categoryId,
                            condition = d.condition,
                            price = d.price,
                            isNegotiable = d.isNegotiable,
                            description = d.description,
                            cityName = d.cityName,
                            photos = d.photos.map { name -> FormPhoto.Local(draftRepository.photoUri(name)) },
                            errors = emptyMap(),
                        )
                    }
                    showMessage(UiText.Res(R.string.draft_loaded))
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    fun dismissProhibitedNotice() {
        _state.update { it.copy(showProhibitedNotice = false) }
        viewModelScope.launch { sessionManager.setProhibitedNoticeSeen() }
    }

    fun onTitleChange(value: String) = edit("title") { it.copy(title = value.take(80)) }
    fun onCategoryChange(id: Int) = edit("categoryId") { it.copy(categoryId = id) }
    fun onConditionChange(value: String) = edit("condition") { it.copy(condition = value) }
    fun onPriceChange(value: String) = edit("price") { it.copy(price = Formatters.digitsOnly(value)) }
    fun onNegotiableChange(value: Boolean) = _state.update { it.copy(isNegotiable = value) }
    fun onDescriptionChange(value: String) = edit("description") { it.copy(description = value.take(2000)) }
    fun onCityChange(value: String) = edit("cityName") { it.copy(cityName = value) }

    fun addPhotos(uris: List<Uri>) = edit("images") { state ->
        val added = uris.take(state.remainingPhotos).map { FormPhoto.Local(it.toString()) }
        state.copy(photos = state.photos + added)
    }

    fun removePhoto(index: Int) = edit("images") { it.copy(photos = it.photos.filterIndexed { i, _ -> i != index }) }

    /** Mengurutkan foto: foto pertama menjadi foto sampul (REQ-PRD-04). */
    fun movePhoto(index: Int, offset: Int) = _state.update { state ->
        val target = index + offset
        if (target !in state.photos.indices) return@update state
        val list = state.photos.toMutableList()
        val item = list.removeAt(index)
        list.add(target, item)
        state.copy(photos = list)
    }

    /** "Pasang Iklan" atau "Simpan Perubahan". */
    fun submit() {
        val s = _state.value
        if (s.isSaving || s.lockedMessage != null) return
        val price = Formatters.parsePrice(s.price)
        val errors = buildMap<String, UiText> {
            Validators.productTitle(s.title).toUiText()?.let { put("title", it) }
            if (s.categoryId == null) put("categoryId", UiText.Res(R.string.validation_category))
            if (s.condition == null) put("condition", UiText.Res(R.string.validation_condition))
            Validators.productPrice(price).toUiText()?.let { put("price", it) }
            Validators.productDescription(s.description).toUiText()?.let { put("description", it) }
            Validators.required(s.cityName).toUiText()?.let { put("cityName", it) }
            Validators.productPhotos(s.photos.size).toUiText()?.let { put("images", it) }
        }
        if (errors.isNotEmpty() || price == null || s.categoryId == null || s.condition == null) {
            _state.update { it.copy(errors = errors) }
            showMessage(UiText.Res(R.string.form_check_fields))
            return
        }

        val input = ProductInput(s.title, s.categoryId, s.condition, price, s.isNegotiable, s.description, s.cityName)
        _state.update { it.copy(isSaving = true, errors = emptyMap()) }
        viewModelScope.launch {
            val result = if (s.isEdit) productRepository.update(productId, input, s.photos) else productRepository.create(input, s.photos)
            when (result) {
                is ApiResult.Success -> {
                    if (s.isEdit) {
                        _state.update { it.copy(isSaving = false) }
                        send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.product_saved))))
                    } else {
                        // REQ-FILE-03: draf otomatis dihapus setelah iklan berhasil dipasang
                        s.draftId?.let { draftRepository.delete(it) }
                        _state.value = ProductFormState(categories = s.categories, cityName = s.cityName)
                        refreshDrafts()
                        showMessage(result.messageOr(UiText.Res(R.string.product_posted)))
                        send(UiEvent.OpenProduct(result.data.id))
                    }
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(isSaving = false, errors = result.fieldErrors.mapValues { (_, v) -> UiText.Raw(v) })
                    }
                    showMessage(result.message)
                }
            }
        }
    }

    /** "Simpan Draf" (REQ-FILE-01): data formulir ke JSON, foto disalin ke drafts/img/. */
    fun saveDraft() {
        val s = _state.value
        if (s.isEdit || s.isSavingDraft) return
        if (s.title.isBlank() && s.photos.isEmpty() && s.description.isBlank()) {
            showMessage(UiText.Res(R.string.draft_empty))
            return
        }
        _state.update { it.copy(isSavingDraft = true) }
        viewModelScope.launch {
            val draft = AdDraft(
                id = s.draftId ?: draftRepository.newId(),
                savedAt = System.currentTimeMillis(),
                title = s.title,
                categoryId = s.categoryId,
                categoryName = s.categoryName,
                condition = s.condition,
                price = s.price,
                isNegotiable = s.isNegotiable,
                description = s.description,
                cityName = s.cityName,
            )
            val uris = s.photos.filterIsInstance<FormPhoto.Local>().map { it.uri }
            when (val result = draftRepository.save(draft, uris, isNew = s.draftId == null)) {
                is ApiResult.Success -> {
                    val saved = result.data
                    _state.update {
                        it.copy(
                            isSavingDraft = false,
                            draftId = saved.id,
                            photos = saved.photos.map { name -> FormPhoto.Local(draftRepository.photoUri(name)) },
                        )
                    }
                    refreshDrafts()
                    showMessage(UiText.Res(R.string.draft_saved))
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isSavingDraft = false) }
                    showMessage(result.message)
                }
            }
        }
    }

    /** Mulai iklan baru (mengosongkan formulir; draf yang tersimpan tidak terhapus). */
    fun startNew() {
        val s = _state.value
        _state.value = ProductFormState(categories = s.categories, cityName = s.cityName, drafts = s.drafts)
    }

    private fun edit(field: String, transform: (ProductFormState) -> ProductFormState) =
        _state.update { transform(it).copy(errors = it.errors - field) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                ProductFormViewModel(c.productRepository, c.categoryRepository, c.draftRepository, c.sessionManager, createSavedStateHandle())
            }
        }
    }
}
