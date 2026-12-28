package com.lakubekas.app.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.AdminStats
import com.lakubekas.app.data.model.MonthCount
import com.lakubekas.app.data.model.Report
import com.lakubekas.app.data.repository.AdminRepository
import com.lakubekas.app.data.repository.NotificationRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.ReportStatusBadge
import com.lakubekas.app.ui.components.BadgedIconButton
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbRefreshBox
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.SectionHeader
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.Tile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val stats: AdminStats? = null,
    val error: UiText? = null,
    val unread: Int = 0,
)

/** Dashboard Admin: statistik ringkas dan 5 laporan terbaru (REQ-ADM-01). */
class AdminDashboardViewModel(
    private val adminRepository: AdminRepository,
    private val notificationRepository: NotificationRepository,
) : BaseViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    fun load(pull: Boolean = false) {
        _state.update { it.copy(isRefreshing = pull, error = null) }
        viewModelScope.launch {
            when (val result = adminRepository.stats()) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, isRefreshing = false, stats = result.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, isRefreshing = false, error = result.message) }
            }
            val unread = notificationRepository.unreadCount()
            if (unread is ApiResult.Success) _state.update { it.copy(unread = unread.data) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                AdminDashboardViewModel(c.adminRepository, c.notificationRepository)
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    onOpenReport: (Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onSeeReports: () -> Unit,
    viewModel: AdminDashboardViewModel = viewModel(factory = AdminDashboardViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_admin_dashboard)) {
            BadgedIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.action_notifications),
                count = state.unread,
                onClick = onOpenNotifications,
            )
        }
        val stats = state.stats
        LbRefreshBox(isRefreshing = state.isRefreshing, onRefresh = { viewModel.load(pull = true) }, modifier = Modifier.weight(1f)) {
            when {
                state.isLoading && stats == null -> LoadingView()
                stats == null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(Icons.Outlined.Group, stringResource(R.string.stat_users), stats.totalUsers, Modifier.weight(1f))
                        StatCard(Icons.Outlined.PersonOff, stringResource(R.string.stat_suspended), stats.suspendedUsers, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(Icons.Outlined.Inventory2, stringResource(R.string.stat_active_products), stats.activeProducts, Modifier.weight(1f))
                        StatCard(Icons.Outlined.Block, stringResource(R.string.stat_blocked_products), stats.blockedProducts, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(Icons.Outlined.CheckCircle, stringResource(R.string.stat_completed_month), stats.completedThisMonth, Modifier.weight(1f))
                        StatCard(Icons.Outlined.Flag, stringResource(R.string.stat_open_reports), stats.openReports, Modifier.weight(1f))
                    }
                    MonthlyChart(stats.completedPerMonth)
                    SectionHeader(
                        title = stringResource(R.string.dashboard_latest_reports),
                        actionText = stringResource(R.string.action_see_all),
                        onAction = onSeeReports,
                    )
                    if (stats.latestReports.isEmpty()) {
                        Text(stringResource(R.string.reports_empty_title), color = InkSecondary)
                    }
                    stats.latestReports.forEach { report -> ReportRow(report = report, onClick = { onOpenReport(report.id) }) }
                }
            }
        }
    }
}

@Composable
private fun StatCard(icon: ImageVector, label: String, value: Int, modifier: Modifier = Modifier) {
    LbCard(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(Tile, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = Ink) }
        Text(value.toString(), style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
    }
}

/** Grafik batang transaksi selesai per bulan (6 bulan terakhir). */
@Composable
private fun MonthlyChart(data: List<MonthCount>) {
    val max = (data.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
    LbCard {
        Text(stringResource(R.string.dashboard_chart_title), style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            data.forEach { item ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(item.total.toString(), style = MaterialTheme.typography.labelSmall)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.75f * item.total / max + 0.02f)
                            .background(Ink, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
                    )
                    Text(DateFormats.shortMonth(item.month), style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }
            }
        }
    }
}

@Composable
fun ReportRow(report: Report, onClick: () -> Unit) {
    LbCard(onClick = onClick, modifier = Modifier.padding(vertical = 4.dp)) {
        ProductMiniRow(
            title = report.product.title,
            thumbnailUrl = report.product.thumbnailUrl,
            subtitle = stringResource(Labels.reportReason(report.reason)) + " · " +
                stringResource(R.string.report_by, report.reporter.name) + " · " + DateFormats.date(report.createdAt),
            trailing = { ReportStatusBadge(report.status) },
            imageSize = 52.dp,
        )
    }
}
