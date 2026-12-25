package com.lakubekas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.DangerContainer
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.Tile

/** Variasi tombol pil (SRS 4.1): hitam untuk aksi utama, bergaris untuk aksi kedua, abu-abu netral, merah destruktif. */
enum class LbButtonStyle { Primary, Outline, Gray, Danger }

@Composable
fun LbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: LbButtonStyle = LbButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(percent = 50)
    val sized = modifier.heightIn(min = 52.dp)
    val isEnabled = enabled && !loading
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = LocalContentColor.current,
            )
        } else {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }

    when (style) {
        LbButtonStyle.Primary -> Button(
            onClick = onClick,
            modifier = sized,
            enabled = isEnabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Ink,
                contentColor = Color.White,
                disabledContainerColor = Ink.copy(alpha = 0.45f),
                disabledContentColor = Color.White,
            ),
            content = content,
        )
        LbButtonStyle.Outline -> OutlinedButton(
            onClick = onClick,
            modifier = sized,
            enabled = isEnabled,
            shape = shape,
            border = BorderStroke(2.dp, if (isEnabled) Ink else Ink.copy(alpha = 0.3f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink, containerColor = Color.White),
            content = content,
        )
        LbButtonStyle.Gray -> Button(
            onClick = onClick,
            modifier = sized,
            enabled = isEnabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Tile,
                contentColor = Ink,
                disabledContainerColor = Tile,
                disabledContentColor = Ink.copy(alpha = 0.4f),
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            content = content,
        )
        LbButtonStyle.Danger -> Button(
            onClick = onClick,
            modifier = sized,
            enabled = isEnabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = DangerContainer,
                contentColor = Danger,
                disabledContainerColor = DangerContainer,
                disabledContentColor = Danger.copy(alpha = 0.4f),
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            content = content,
        )
    }
}
