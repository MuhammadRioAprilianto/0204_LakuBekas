package com.lakubekas.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lakubekas.app.R
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.Tile

private data class Tip(val icon: ImageVector, val title: Int, val body: Int)

private val tips = listOf(
    Tip(Icons.Outlined.Storefront, R.string.tip_public_place_title, R.string.tip_public_place_body),
    Tip(Icons.Outlined.Search, R.string.tip_check_item_title, R.string.tip_check_item_body),
    Tip(Icons.Outlined.Payments, R.string.tip_payment_title, R.string.tip_payment_body),
    Tip(Icons.AutoMirrored.Outlined.Chat, R.string.tip_in_app_title, R.string.tip_in_app_body),
    Tip(Icons.Outlined.Groups, R.string.tip_bring_friend_title, R.string.tip_bring_friend_body),
    Tip(Icons.Outlined.Report, R.string.tip_report_title, R.string.tip_report_body),
)

/** Daftar Tips Transaksi Aman (NFR-SAFE-01), dipakai di halaman Profil dan saat checkout pertama. */
@Composable
fun SafetyTipsList() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        tips.forEach { tip ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(Tile, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(tip.icon, contentDescription = null, tint = Ink)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(tip.title), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(tip.body), style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                }
            }
        }
    }
}

@Composable
fun SafetyTipsScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_safety_tips), onBack = onBack)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.safety_intro), style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
            SafetyTipsList()
        }
    }
}
