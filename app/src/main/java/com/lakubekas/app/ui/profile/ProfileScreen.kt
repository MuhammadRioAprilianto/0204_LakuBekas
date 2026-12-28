package com.lakubekas.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.MenuRow
import com.lakubekas.app.ui.components.RatingSummary
import com.lakubekas.app.ui.components.StatusBadge
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.Tile

/** Tujuan navigasi dari menu Profil. */
enum class ProfileMenu {
    EditProfile, MyProducts, Transactions, Favorites, Addresses, MyReviews, MyReports, Documents, Notifications, SafetyTips,
}

@Composable
fun ProfileScreen(
    onNavigate: (ProfileMenu) -> Unit,
    onLoggedOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    val loggedOutMessage = stringResource(R.string.logout_success)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LaunchedEffect(Unit) {
        viewModel.loggedOut.collect {
            showLogoutConfirm = false
            onShowMessage(loggedOutMessage)
            onLoggedOut()
        }
    }

    val user = state.user
    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_profile))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (user != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UserAvatar(name = user.name, avatarUrl = user.avatarUrl, size = 104.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(user.name, style = MaterialTheme.typography.titleLarge)
                    Text(user.email, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                    StatusBadge(
                        text = stringResource(if (user.isAdmin) R.string.profile_role_admin else R.string.profile_role_member),
                        background = Tile,
                        content = Ink,
                    )
                    state.stats?.let { stats ->
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            RatingSummary(average = Formatters.rating(stats.ratingAvg), count = stats.ratingCount)
                            Text(stringResource(R.string.detail_seller_sold, stats.soldCount), style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            text = stringResource(R.string.profile_joined, DateFormats.monthYear(stats.createdAt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = DividerColor)
                Spacer(Modifier.height(8.dp))

                MenuRow(Icons.Outlined.Edit, stringResource(R.string.menu_edit_profile), { onNavigate(ProfileMenu.EditProfile) })
                if (!user.isAdmin) {
                    MenuRow(Icons.Outlined.Inventory2, stringResource(R.string.title_my_products), { onNavigate(ProfileMenu.MyProducts) })
                    MenuRow(Icons.AutoMirrored.Outlined.ReceiptLong, stringResource(R.string.title_transactions), { onNavigate(ProfileMenu.Transactions) })
                    MenuRow(Icons.Outlined.FavoriteBorder, stringResource(R.string.title_favorites), { onNavigate(ProfileMenu.Favorites) })
                    MenuRow(Icons.Outlined.Place, stringResource(R.string.title_addresses), { onNavigate(ProfileMenu.Addresses) })
                    MenuRow(Icons.Outlined.RateReview, stringResource(R.string.title_my_reviews), { onNavigate(ProfileMenu.MyReviews) })
                    MenuRow(Icons.Outlined.Flag, stringResource(R.string.title_my_reports), { onNavigate(ProfileMenu.MyReports) })
                    MenuRow(Icons.Outlined.Folder, stringResource(R.string.title_documents), { onNavigate(ProfileMenu.Documents) })
                }
                MenuRow(
                    Icons.Outlined.Notifications,
                    stringResource(R.string.title_notifications),
                    { onNavigate(ProfileMenu.Notifications) },
                    badge = state.unreadCount,
                )
                if (!user.isAdmin) {
                    MenuRow(Icons.Outlined.Shield, stringResource(R.string.title_safety_tips), { onNavigate(ProfileMenu.SafetyTips) })
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = DividerColor)
                MenuRow(
                    Icons.AutoMirrored.Outlined.Logout,
                    stringResource(R.string.profile_logout),
                    { showLogoutConfirm = true },
                    destructive = true,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showLogoutConfirm) {
        LbConfirmSheet(
            title = stringResource(R.string.logout_confirm_title),
            message = stringResource(R.string.logout_confirm_message),
            confirmText = stringResource(R.string.logout_confirm_yes),
            onConfirm = viewModel::logout,
            onDismiss = { showLogoutConfirm = false },
            loading = state.isLoggingOut,
        )
    }
}
