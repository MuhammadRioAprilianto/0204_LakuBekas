package com.lakubekas.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lakubekas.app.R
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.OutlineColor

/** Bottom sheet bersudut 40 dp (SRS 4.1). Dipakai untuk konfirmasi, filter, penawaran, dsb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LbBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp),
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = OutlineColor) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
fun SheetTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    HorizontalDivider(color = DividerColor)
}

/** Konfirmasi aksi destruktif dengan tombol "Batal" dan "Ya, …" (SRS 4.1, NFR-SAFE-03). */
@Composable
fun LbConfirmSheet(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    loading: Boolean = false,
) {
    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(title)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LbButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                style = LbButtonStyle.Gray,
                enabled = !loading,
                modifier = Modifier.weight(1f),
            )
            LbButton(
                text = confirmText,
                onClick = onConfirm,
                loading = loading,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Ditampilkan saat Guest menekan fitur yang membutuhkan login (REQ-ROLE, SRS 3.2). */
@Composable
fun GuestGateSheet(
    onDismiss: () -> Unit,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
) {
    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.guest_gate_title))
        Text(
            text = stringResource(R.string.guest_gate_message),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LbButton(
                text = stringResource(R.string.register_button),
                onClick = onRegister,
                style = LbButtonStyle.Gray,
                modifier = Modifier.weight(1f),
            )
            LbButton(
                text = stringResource(R.string.login_button),
                onClick = onLogin,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Sheet berisi satu kolom isian, misalnya alasan pembatalan, catatan favorit, harga tawar balik.
 * @param validate mengembalikan pesan error atau null bila valid
 */
@Composable
fun InputSheet(
    title: String,
    confirmText: String,
    placeholder: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    initialValue: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = false,
    loading: Boolean = false,
    serverError: String? = null,
    validate: @Composable (String) -> String? = { null },
    transform: (String) -> String = { it },
    extraContent: (@Composable (String) -> Unit)? = null,
) {
    var value by rememberSaveable { mutableStateOf(initialValue) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val error = if (submitted) validate(value) else null
    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(title)
        if (message != null) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        }
        LbTextField(
            value = value,
            onValueChange = { value = transform(it) },
            placeholder = placeholder,
            error = error ?: serverError,
            keyboardOptions = keyboardOptions,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            modifier = modifier,
        )
        extraContent?.invoke(value)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LbButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                style = LbButtonStyle.Gray,
                enabled = !loading,
                modifier = Modifier.weight(1f),
            )
            val currentError = validate(value)
            LbButton(
                text = confirmText,
                onClick = {
                    submitted = true
                    if (currentError == null) onConfirm(value)
                },
                loading = loading,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Pilihan dari daftar (kategori, provinsi, kota, alamat). */
@Composable
fun <T> OptionSheet(
    title: String,
    options: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    selected: ((T) -> Boolean) = { false },
    icon: ((T) -> ImageVector)? = null,
    maxHeight: Dp = 460.dp,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(title)
        header?.invoke()
        LazyColumn(modifier = Modifier.heightIn(max = maxHeight)) {
            items(options) { option ->
                val isSelected = selected(option)
                Surface(
                    onClick = { onSelect(option) },
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (icon != null) Icon(icon(option), contentDescription = null, tint = Ink)
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = Ink)
                    }
                }
            }
        }
        footer?.invoke()
    }
}

/** Teks peringatan merah kecil di dalam sheet. */
@Composable
fun SheetError(text: String) {
    Text(text, color = Danger, style = MaterialTheme.typography.bodyMedium)
}
