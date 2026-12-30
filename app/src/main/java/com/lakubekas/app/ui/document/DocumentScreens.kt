package com.lakubekas.app.ui.document

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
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
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.local.AdDraft
import com.lakubekas.app.data.local.DraftRepository
import com.lakubekas.app.data.local.ReceiptFile
import com.lakubekas.app.data.local.ReceiptRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.components.EmptyView
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbTabs
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.navigation.DocumentsRoute
import com.lakubekas.app.ui.navigation.PdfViewerRoute
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant

// =================================== Dokumen Saya ===================================

data class DocumentsState(
    val tab: Int = 0,
    val isLoading: Boolean = true,
    val drafts: List<AdDraft> = emptyList(),
    val receipts: List<ReceiptFile> = emptyList(),
    val error: UiText? = null,
)

/** "Dokumen Saya": membaca dan menghapus draf iklan (JSON) dan nota transaksi (PDF) di penyimpanan lokal (SRS 3.13). */
class DocumentsViewModel(
    private val draftRepository: DraftRepository,
    private val receiptRepository: ReceiptRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    private val _state = MutableStateFlow(DocumentsState(tab = savedStateHandle.toRoute<DocumentsRoute>().tab))
    val state: StateFlow<DocumentsState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            val drafts = draftRepository.list()
            val receipts = receiptRepository.list()
            _state.update {
                it.copy(
                    isLoading = false,
                    drafts = (drafts as? ApiResult.Success)?.data ?: it.drafts,
                    receipts = (receipts as? ApiResult.Success)?.data ?: it.receipts,
                    error = (drafts as? ApiResult.Error)?.message ?: (receipts as? ApiResult.Error)?.message,
                )
            }
        }
    }

    fun selectTab(index: Int) = _state.update { it.copy(tab = index) }

    fun photoUri(name: String): String = draftRepository.photoUri(name)

    fun receiptFile(name: String): File? = receiptRepository.file(name)

    /** REQ-FILE-03 */
    fun deleteDraft(draft: AdDraft) {
        viewModelScope.launch {
            when (val result = draftRepository.delete(draft.id)) {
                is ApiResult.Success -> {
                    showMessage(UiText.Res(R.string.draft_deleted))
                    load()
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    /** REQ-FILE-06 */
    fun deleteReceipt(receipt: ReceiptFile) {
        viewModelScope.launch {
            when (val result = receiptRepository.delete(receipt.name)) {
                is ApiResult.Success -> {
                    showMessage(UiText.Res(R.string.receipt_deleted))
                    load()
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                DocumentsViewModel(c.draftRepository, c.receiptRepository, createSavedStateHandle())
            }
        }
    }
}

@Composable
fun DocumentsScreen(
    onBack: () -> Unit,
    onOpenDraft: (draftId: String) -> Unit,
    onOpenReceipt: (fileName: String) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: DocumentsViewModel = viewModel(factory = DocumentsViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var deleteDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteReceipt by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_documents), onBack = onBack)
        LbTabs(
            tabs = listOf(
                stringResource(R.string.documents_tab_drafts, state.drafts.size),
                stringResource(R.string.documents_tab_receipts, state.receipts.size),
            ),
            selectedIndex = state.tab,
            onSelect = viewModel::selectTab,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Text(
            text = stringResource(if (state.tab == 0) R.string.documents_drafts_hint else R.string.documents_receipts_hint),
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        when {
            state.isLoading -> LoadingView()
            state.error != null && state.drafts.isEmpty() && state.receipts.isEmpty() ->
                ErrorView(message = state.error?.asString().orEmpty(), onRetry = viewModel::load)
            state.tab == 0 && state.drafts.isEmpty() -> EmptyView(
                icon = Icons.Outlined.Drafts,
                title = stringResource(R.string.documents_drafts_empty),
                message = stringResource(R.string.documents_drafts_empty_message),
            )
            state.tab == 1 && state.receipts.isEmpty() -> EmptyView(
                icon = Icons.Outlined.PictureAsPdf,
                title = stringResource(R.string.documents_receipts_empty),
                message = stringResource(R.string.documents_receipts_empty_message),
            )
            state.tab == 0 -> LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
                items(state.drafts, key = { it.id }) { draft ->
                    LbCard(onClick = { onOpenDraft(draft.id) }, modifier = Modifier.padding(vertical = 6.dp)) {
                        ProductMiniRow(
                            title = draft.title.ifBlank { stringResource(R.string.draft_untitled) },
                            thumbnailUrl = draft.photos.firstOrNull()?.let(viewModel::photoUri),
                            subtitle = stringResource(
                                R.string.documents_draft_meta,
                                DateFormats.dateTime(Instant.ofEpochMilli(draft.savedAt).atZone(DateFormats.WIB)),
                                draft.photos.size,
                            ),
                            trailing = {
                                IconButton(onClick = { deleteDraft = draft.id }) {
                                    Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete), tint = Danger)
                                }
                            },
                        )
                    }
                }
            }
            else -> LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
                items(state.receipts, key = { it.name }) { receipt ->
                    LbCard(onClick = { onOpenReceipt(receipt.name) }, modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = Ink, modifier = Modifier.size(36.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(receipt.code, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = DateFormats.dateTime(Instant.ofEpochMilli(receipt.modifiedAt).atZone(DateFormats.WIB)) +
                                        " · " + Formatters.fileSize(receipt.sizeBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            IconButton(onClick = { viewModel.receiptFile(receipt.name)?.let { shareFile(context, it) } }) {
                                Icon(Icons.Outlined.Share, stringResource(R.string.action_share), tint = Ink)
                            }
                            IconButton(onClick = { deleteReceipt = receipt.name }) {
                                Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete), tint = Danger)
                            }
                        }
                    }
                }
            }
        }
    }

    state.drafts.firstOrNull { it.id == deleteDraft }?.let { draft ->
        LbConfirmSheet(
            title = stringResource(R.string.draft_delete_title),
            message = stringResource(R.string.draft_delete_message),
            confirmText = stringResource(R.string.draft_delete_yes),
            onConfirm = {
                viewModel.deleteDraft(draft)
                deleteDraft = null
            },
            onDismiss = { deleteDraft = null },
        )
    }
    state.receipts.firstOrNull { it.name == deleteReceipt }?.let { receipt ->
        LbConfirmSheet(
            title = stringResource(R.string.receipt_delete_title),
            message = stringResource(R.string.receipt_delete_message, receipt.code),
            confirmText = stringResource(R.string.receipt_delete_yes),
            onConfirm = {
                viewModel.deleteReceipt(receipt)
                deleteReceipt = null
            },
            onDismiss = { deleteReceipt = null },
        )
    }
}

/** REQ-FILE-05: bagikan nota melalui FileProvider. */
fun shareFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.receipt_share_title)))
}

// =================================== Penampil PDF ===================================

data class PdfViewerState(
    val isLoading: Boolean = true,
    val pages: List<Bitmap> = emptyList(),
    val error: UiText? = null,
    val showDelete: Boolean = false,
)

/** Membaca nota PDF dengan PdfRenderer (REQ-FILE-05) dan menghapusnya (REQ-FILE-06). */
class PdfViewerViewModel(
    private val repository: ReceiptRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel() {

    val fileName: String = savedStateHandle.toRoute<PdfViewerRoute>().fileName
    private val _state = MutableStateFlow(PdfViewerState())
    val state: StateFlow<PdfViewerState> = _state.asStateFlow()

    fun render(widthPx: Int) {
        if (_state.value.pages.isNotEmpty()) return
        viewModelScope.launch {
            when (val result = repository.render(fileName, widthPx)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, pages = result.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = result.message) }
            }
        }
    }

    fun file(): File? = repository.file(fileName)

    fun showDelete(show: Boolean) = _state.update { it.copy(showDelete = show) }

    fun delete() {
        viewModelScope.launch {
            when (val result = repository.delete(fileName)) {
                is ApiResult.Success -> send(UiEvent.Finish(UiText.Res(R.string.receipt_deleted)))
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    override fun onCleared() {
        _state.value.pages.forEach { it.recycle() }
        super.onCleared()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { PdfViewerViewModel(container().receiptRepository, createSavedStateHandle()) }
        }
    }
}

@Composable
fun PdfViewerScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: PdfViewerViewModel = viewModel(factory = PdfViewerViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val widthPx = with(LocalDensity.current) { (LocalConfiguration.current.screenWidthDp.dp - 40.dp).roundToPx() }

    LaunchedEffect(widthPx) { viewModel.render(widthPx) }
    CollectEvents(viewModel.events, onShowMessage, onFinish = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = viewModel.fileName.removeSuffix(".pdf"), onBack = onBack) {
            IconButton(onClick = { viewModel.file()?.let { shareFile(context, it) } }) {
                Icon(Icons.Outlined.Share, stringResource(R.string.action_share), tint = Ink)
            }
            IconButton(onClick = { viewModel.showDelete(true) }) {
                Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete), tint = Danger)
            }
        }
        when {
            state.isLoading -> LoadingView()
            state.error != null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = { viewModel.render(widthPx) })
            else -> LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.pages) { page ->
                    Image(
                        bitmap = page.asImageBitmap(),
                        contentDescription = stringResource(R.string.receipt_title),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
            }
        }
    }

    if (state.showDelete) {
        LbConfirmSheet(
            title = stringResource(R.string.receipt_delete_title),
            message = stringResource(R.string.receipt_delete_message, viewModel.fileName.removeSuffix(".pdf")),
            confirmText = stringResource(R.string.receipt_delete_yes),
            onConfirm = viewModel::delete,
            onDismiss = { viewModel.showDelete(false) },
        )
    }
}
