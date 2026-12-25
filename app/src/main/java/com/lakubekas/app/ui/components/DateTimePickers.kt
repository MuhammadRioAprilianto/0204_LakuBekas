package com.lakubekas.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.lakubekas.app.R
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InputFill
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Dialog pilih tanggal (Material 3).
 * @param allowPast false = tanggal sebelum hari ini tidak bisa dipilih (jadwal transaksi, REQ-TRX-02)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LbDatePickerDialog(
    initial: LocalDate?,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    allowPast: Boolean = true,
    allowFuture: Boolean = true,
) {
    val today = DateFormats.now().toLocalDate()
    val todayUtcMillis = today.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                (allowPast || utcTimeMillis >= todayUtcMillis) && (allowFuture || utcTimeMillis <= todayUtcMillis)
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    onPicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                }
            }) { Text(stringResource(R.string.action_choose), color = Ink) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = Ink) }
        },
    ) {
        DatePicker(
            state = state,
            colors = DatePickerDefaults.colors(
                selectedDayContainerColor = Ink,
                todayDateBorderColor = Ink,
                todayContentColor = Ink,
                selectedYearContainerColor = Ink,
            ),
        )
    }
}

/** Dialog pilih jam (format 24 jam, WIB). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LbTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onPicked: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(stringResource(R.string.checkout_pick_time)) },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = InputFill,
                    selectorColor = Ink,
                    timeSelectorSelectedContainerColor = Ink,
                    timeSelectorSelectedContentColor = Color.White,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onPicked(state.hour, state.minute) }) { Text(stringResource(R.string.action_choose), color = Ink) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = Ink) }
        },
    )
}
