package com.lakubekas.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lakubekas.app.R
import com.lakubekas.app.ui.components.EmptyView
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.theme.Ink

/** Logo Laku Bekas: lingkaran hitam berisi ikon label harga. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 92.dp) {
    Box(
        modifier = modifier
            .size(size)
            .background(Ink, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Sell,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size / 2),
        )
    }
}

/**
 * REQ-ROLE-03: ditampilkan bila Guest membuka rute Member yang membutuhkan login
 * (misalnya dari tautan notifikasi atau tombol kembali setelah logout).
 */
@Composable
fun LoginRequiredScreen(onLogin: () -> Unit, onBack: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.guest_gate_title), onBack = onBack)
        EmptyView(
            icon = Icons.Outlined.Lock,
            title = stringResource(R.string.guest_gate_title),
            message = stringResource(R.string.guest_gate_message),
            action = {
                LbButton(text = stringResource(R.string.login_button), onClick = onLogin, leadingIcon = Icons.AutoMirrored.Outlined.Login)
            },
        )
    }
}

/** REQ-ROLE-03: rute Admin dibuka oleh Member, atau rute jual beli dibuka oleh Admin. */
@Composable
fun AccessDeniedScreen(onBack: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.access_denied_title), onBack = onBack)
        EmptyView(
            icon = Icons.Outlined.Lock,
            title = stringResource(R.string.access_denied_title),
            message = stringResource(R.string.access_denied_message),
        )
    }
}
