package com.jefflabonte.versa_hud.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.8.sp
    )
)

val Typography.hudSpeed: TextStyle
    get() = headlineLarge.copy(fontWeight = FontWeight.Bold)

val Typography.hudSpeedUnit: TextStyle
    get() = titleLarge.copy(
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold
    )

val Typography.hudStatus: TextStyle
    get() = labelSmall

val Typography.hudStaleMessage: TextStyle
    get() = titleMedium

val Typography.hudTripSummary: TextStyle
    get() = labelSmall

val Typography.hudMetric: TextStyle
    get() = bodyMedium
