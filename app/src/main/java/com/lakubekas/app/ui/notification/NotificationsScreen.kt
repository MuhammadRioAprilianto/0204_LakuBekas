package com.lakubekas.app.ui.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.lakubekas.app.core.network.map
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.data.model.AppNotification
import com.lakubekas.app.data.repository.NotificationRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.PagedList
import com.lakubekas.app.ui.common.PagedState
import com.lakubekas.app.ui.common.relativeText
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.PagedColumn
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InkTertiary
import com.lakubekas.app.ui.theme.Tile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Notifikasi in-app: daftar, tandai satu/semua dibaca, buka halaman terkait (REQ-NTF-02..04). */
class NotificationsViewModel(private val repository: NotificationRepository) : BaseViewModel() {

    private val _unread = MutableStateFlow(0)
    val unread: StateFlow<Int> = _unread.asStateFlow()

    private val list = PagedList(viewModelScope, ::showMessage) { page ->
        repository.list(page).map { result ->
            _unread.value = result.unreadCount
            result.page
        }
    }
    val listState: StateFlow<PagedState<AppNotification>> = list.state

    fun onResume() = list.refresh()

    fun markRead(item: AppNotification) {
        if (item.isRead) return
        list.updateItems { items -> items.map { if (it.id == item.id) it.copy(isRead = true) else it } }
        _unread.value = (_unread.value - 1).coerceAtLeast(0)
        viewModelScope.launch { repository.markRead(item.id) }
    }

    fun markAllRead() {
        viewModelScope.launch {
            when (val result = repository.markAllRead()) {
                is ApiResult.Success -> {
                    list.updateItems { items -> items.map { it.copy(isRead = true) } }
                    _unread.value = 0
                    showMessage(result.messageOr(UiText.Res(R.string.notifications_all_read)))
                }
                is ApiResult.Error -> showMessage(result.message)
            }
        }
    }

    fun refresh() = list.refresh(pullToRefresh = true)
    fun loadMore() = list.loadMore()

    companion object {
        val Factory = viewModelFactory { initializer { NotificationsViewModel(container().notificationRepository) } }
    }
}

/**
 * @param onOpen membuka halaman terkait berdasarkan ref_type & ref_id (REQ-NTF-04)
 */
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpen: (refType: String, refId: Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: NotificationsViewModel = viewModel(factory = NotificationsViewModel.Factory),
) {
    val list by viewModel.listState.collectAsStateWithLifecycle()
    val unread by viewModel.unread.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_notifications), onBack = onBack) {
            if (unread > 0) {
                TextButton(onClick = viewModel::markAllRead) {
                    Icon(Icons.Outlined.DoneAll, contentDescription = null, tint = Ink)
                    Text(stringResource(R.string.notifications_mark_all), color = Ink, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        PagedColumn(
            state = list,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyIcon = Icons.Outlined.NotificationsNone,
            emptyTitle = stringResource(R.string.notifications_empty_title),
            emptyMessage = stringResource(R.string.notifications_empty_message),
            key = { it.id },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f),
        ) { item ->
            NotificationItem(item = item, onClick = {
                viewModel.markRead(item)
                val refType = item.refType
                val refId = item.refId
                if (refType != null && refId != null) onOpen(refType, refId)
            })
        }
    }
}

@Composable
private fun NotificationItem(item: AppNotification, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (item.isRead) Color.White else Tile,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (item.isRead) Tile else Ink, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(iconFor(item.refType), contentDescription = null, tint = if (item.isRead) Ink else Color.White)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall)
                Text(item.body, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Text(relativeText(item.createdAt), style = MaterialTheme.typography.labelSmall, color = InkTertiary)
            }
            if (!item.isRead) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .background(Ink, CircleShape),
                )
            }
        }
    }
}

private fun iconFor(refType: String?): ImageVector = when (refType) {
    "offer" -> Icons.Outlined.LocalOffer
    "transaction" -> Icons.AutoMirrored.Outlined.ReceiptLong
    "product" -> Icons.Outlined.Inventory2
    "report" -> Icons.Outlined.Flag
    else -> Icons.Outlined.Notifications
}
