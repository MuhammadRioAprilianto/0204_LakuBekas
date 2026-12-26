package com.lakubekas.app.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PedalBike
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Toys
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.ui.components.StatusBadge
import com.lakubekas.app.ui.theme.StatusDangerBg
import com.lakubekas.app.ui.theme.StatusDangerInk
import com.lakubekas.app.ui.theme.StatusInfoBg
import com.lakubekas.app.ui.theme.StatusInfoInk
import com.lakubekas.app.ui.theme.StatusNeutralBg
import com.lakubekas.app.ui.theme.StatusNeutralInk
import com.lakubekas.app.ui.theme.StatusPendingBg
import com.lakubekas.app.ui.theme.StatusPendingInk
import com.lakubekas.app.ui.theme.StatusSuccessBg
import com.lakubekas.app.ui.theme.StatusSuccessInk

/** Warna lembut label status (SRS 4.1). */
private enum class Tone(val bg: Color, val ink: Color) {
    Pending(StatusPendingBg, StatusPendingInk),
    Info(StatusInfoBg, StatusInfoInk),
    Success(StatusSuccessBg, StatusSuccessInk),
    Danger(StatusDangerBg, StatusDangerInk),
    Neutral(StatusNeutralBg, StatusNeutralInk),
}

@Composable
private fun Badge(labelRes: Int, tone: Tone, modifier: Modifier) =
    StatusBadge(text = stringResource(labelRes), background = tone.bg, content = tone.ink, modifier = modifier)

@Composable
fun ProductStatusBadge(status: String, modifier: Modifier = Modifier) = Badge(
    Labels.productStatus(status),
    when (status) {
        "active" -> Tone.Success
        "reserved" -> Tone.Pending
        "sold" -> Tone.Info
        "blocked" -> Tone.Danger
        else -> Tone.Neutral
    },
    modifier,
)

@Composable
fun OfferStatusBadge(status: String, modifier: Modifier = Modifier) = Badge(
    Labels.offerStatus(status),
    when (status) {
        "pending" -> Tone.Pending
        "countered" -> Tone.Info
        "accepted" -> Tone.Success
        "rejected" -> Tone.Danger
        else -> Tone.Neutral
    },
    modifier,
)

@Composable
fun TransactionStatusBadge(status: String, modifier: Modifier = Modifier) = Badge(
    Labels.transactionStatus(status),
    when (status) {
        "waiting" -> Tone.Pending
        "confirmed", "handover" -> Tone.Info
        "completed" -> Tone.Success
        else -> Tone.Danger
    },
    modifier,
)

@Composable
fun ReportStatusBadge(status: String, modifier: Modifier = Modifier) = Badge(
    Labels.reportStatus(status),
    when (status) {
        "open" -> Tone.Pending
        "reviewed" -> Tone.Info
        "resolved" -> Tone.Success
        else -> Tone.Neutral
    },
    modifier,
)

@Composable
fun UserStatusBadge(status: String, modifier: Modifier = Modifier) = Badge(
    Labels.userStatus(status),
    if (status == "suspended") Tone.Danger else Tone.Success,
    modifier,
)

/** Ikon kategori dari set ikon Material (REQ-CAT-01). Kunci = nama ikon yang disimpan di database. */
object CategoryIcons {
    val options: List<Pair<String, ImageVector>> = listOf(
        "devices" to Icons.Outlined.Devices,
        "phone_android" to Icons.Outlined.PhoneAndroid,
        "laptop" to Icons.Outlined.Laptop,
        "headphones" to Icons.Outlined.Headphones,
        "camera" to Icons.Outlined.CameraAlt,
        "chair" to Icons.Outlined.Chair,
        "bed" to Icons.Outlined.Bed,
        "kitchen" to Icons.Outlined.Kitchen,
        "menu_book" to Icons.AutoMirrored.Outlined.MenuBook,
        "school" to Icons.Outlined.School,
        "checkroom" to Icons.Outlined.Checkroom,
        "watch" to Icons.Outlined.Watch,
        "pedal_bike" to Icons.Outlined.PedalBike,
        "sports_esports" to Icons.Outlined.SportsEsports,
        "music_note" to Icons.Outlined.MusicNote,
        "directions_car" to Icons.Outlined.DirectionsCar,
        "toys" to Icons.Outlined.Toys,
        "category" to Icons.Outlined.Category,
    )

    private val byKey = options.toMap()

    fun of(key: String?): ImageVector = byKey[key] ?: Icons.Outlined.Category
}
