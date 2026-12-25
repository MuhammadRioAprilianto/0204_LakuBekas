package com.lakubekas.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lakubekas.app.core.util.ImageUrl
import com.lakubekas.app.ui.theme.InkTertiary
import com.lakubekas.app.ui.theme.Tile

/**
 * Gambar dari server (atau URI lokal) dengan latar abu-abu (SRS 4.1) dan cache Coil (NFR-PERF-04).
 * Path relatif server otomatis diubah menjadi URL lengkap.
 */
@Composable
fun NetImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val model = if (url != null && (url.startsWith("content://") || url.startsWith("file://"))) url else ImageUrl.resolve(url)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Tile),
        contentAlignment = Alignment.Center,
    ) {
        if (model == null) {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = InkTertiary)
        } else {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Avatar: foto profil bila ada, selain itu inisial nama. */
@Composable
fun UserAvatar(
    name: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    if (avatarUrl.isNullOrBlank()) {
        InitialAvatar(name = name, size = size, modifier = modifier)
    } else {
        NetImage(
            url = avatarUrl,
            contentDescription = name,
            shape = CircleShape,
            modifier = modifier.size(size),
        )
    }
}
