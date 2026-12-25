package com.lakubekas.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.Tile
import com.lakubekas.app.ui.theme.Urbanist

/** Avatar bulat berisi inisial nama. Foto avatar ditambahkan pada Fase 3. */
@Composable
fun InitialAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    dark: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(if (dark) Ink else Tile, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = Formatters.initials(name),
            color = if (dark) Color.White else Ink,
            fontFamily = Urbanist,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value / 3).sp,
        )
    }
}
