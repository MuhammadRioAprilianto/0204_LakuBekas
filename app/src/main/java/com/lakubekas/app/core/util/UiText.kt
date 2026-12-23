package com.lakubekas.app.core.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Teks yang ditampilkan di UI tetapi dibuat di ViewModel.
 * - [Res]: teks dari strings.xml (validasi, pesan umum) — SRS 6.4
 * - [Raw]: teks apa adanya, misalnya pesan error dari server
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Raw(val value: String) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Res -> stringResource(id, *args.toTypedArray())
    is UiText.Raw -> value
}

/** Versi non-Composable, misalnya untuk Snackbar yang dipicu dari event ViewModel. */
fun UiText.asString(context: Context): String = when (this) {
    is UiText.Res -> context.getString(id, *args.toTypedArray())
    is UiText.Raw -> value
}

/** Membungkus id string resource validasi (null = valid) menjadi [UiText]. */
fun Int?.toUiText(): UiText? = this?.let { UiText.Res(it) }

/** Error field dari server (misalnya "price") menjadi [UiText]. */
fun Map<String, String>.fieldError(name: String): UiText? = this[name]?.let { UiText.Raw(it) }
