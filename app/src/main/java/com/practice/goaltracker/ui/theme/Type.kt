package com.practice.goaltracker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.practice.goaltracker.R

// Inter, bundled in res/font so every phone shows the same letters.
private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)
// Every style uses tabular figures ("tnum") so money and dates never jump.

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    tracking: TextUnit,
) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking,
    fontFeatureSettings = "tnum",
)

val Typography = Typography(
    // Big amounts: Add money input, Detail saved amount, Insights total.
    displayLarge = style(52, 60, FontWeight.Medium, (-2.0).sp),
    displayMedium = style(40, 44, FontWeight.Medium, (-1.4).sp),
    displaySmall = style(34, 40, FontWeight.Bold, (-1.0).sp),
    // Screen titles and section titles.
    headlineLarge = style(30, 36, FontWeight.Medium, (-0.6).sp),
    headlineMedium = style(22, 28, FontWeight.Bold, (-0.44).sp),
    headlineSmall = style(20, 26, FontWeight.Bold, (-0.2).sp),
    // Goal names, list rows, buttons.
    titleLarge = style(17, 22, FontWeight.Medium, (-0.1).sp),
    titleMedium = style(16, 22, FontWeight.Medium, (-0.08).sp),
    titleSmall = style(15, 20, FontWeight.Medium, (-0.08).sp),
    // Running text and meta lines (days left, "of $12,000").
    bodyLarge = style(15, 20, FontWeight.Normal, (-0.08).sp),
    bodyMedium = style(14, 20, FontWeight.Normal, (-0.07).sp),
    bodySmall = style(13, 18, FontWeight.Normal, (-0.06).sp),
    // Status words, nav labels, small captions.
    labelLarge = style(13, 16, FontWeight.Medium, 0.sp),
    labelMedium = style(12, 16, FontWeight.Medium, 0.sp),
    labelSmall = style(12, 16, FontWeight.Normal, 0.sp),
)
