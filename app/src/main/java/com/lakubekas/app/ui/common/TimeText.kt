package com.lakubekas.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lakubekas.app.R
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.RelativeTime

/** "Baru saja", "5 menit lalu", "2 jam lalu", "3 hari lalu", atau tanggal. */
@Composable
fun relativeText(value: String?): String = when (val time = DateFormats.relative(value)) {
    RelativeTime.Unknown -> ""
    RelativeTime.JustNow -> stringResource(R.string.time_just_now)
    is RelativeTime.Minutes -> stringResource(R.string.time_minutes_ago, time.value)
    is RelativeTime.Hours -> stringResource(R.string.time_hours_ago, time.value)
    is RelativeTime.Days -> stringResource(R.string.time_days_ago, time.value)
    is RelativeTime.Date -> time.text
}
