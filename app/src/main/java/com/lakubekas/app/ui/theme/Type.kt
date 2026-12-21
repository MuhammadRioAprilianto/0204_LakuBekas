package com.lakubekas.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lakubekas.app.R

/**
 * Font Urbanist (Google Fonts, lisensi OFL) dibundel di res/font.
 * Lihat README: file .ttf harus disalin ke app/src/main/res/font/ sebelum build.
 */
val Urbanist = FontFamily(
    Font(R.font.urbanist_regular, FontWeight.Normal),
    Font(R.font.urbanist_medium, FontWeight.Medium),
    Font(R.font.urbanist_semibold, FontWeight.SemiBold),
    Font(R.font.urbanist_bold, FontWeight.Bold),
    Font(R.font.urbanist_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, weight: FontWeight, lineHeight: Int = (size * 1.3).toInt(), spacing: Double = 0.0) =
    TextStyle(
        fontFamily = Urbanist,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = spacing.sp,
    )

val LakuBekasTypography = Typography(
    displaySmall = style(32, FontWeight.ExtraBold, 38, -0.5),
    headlineMedium = style(28, FontWeight.ExtraBold, 34, -0.4),
    headlineSmall = style(24, FontWeight.ExtraBold, 30, -0.3),
    titleLarge = style(22, FontWeight.ExtraBold, 28, -0.2),
    titleMedium = style(18, FontWeight.ExtraBold, 24),
    titleSmall = style(16, FontWeight.Bold, 22),
    bodyLarge = style(16, FontWeight.Medium, 24),
    bodyMedium = style(14, FontWeight.Medium, 21),
    bodySmall = style(13, FontWeight.Medium, 19),
    labelLarge = style(15, FontWeight.Bold, 20),
    labelMedium = style(13, FontWeight.SemiBold, 18),
    labelSmall = style(11, FontWeight.SemiBold, 14),
)
