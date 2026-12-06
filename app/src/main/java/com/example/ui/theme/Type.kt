package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val RedditMonoFontFamily = FontFamily(
    Font(R.font.reddit_mono, FontWeight.Normal),
    Font(R.font.reddit_mono, FontWeight.Bold),
)

val MonaSansFontFamily = FontFamily(
    Font(R.font.mona_sans, FontWeight.SemiBold),
    Font(R.font.mona_sans, FontWeight.Bold),
)

val CommissionerFontFamily = FontFamily(
    Font(R.font.commissioner, FontWeight.Normal),
    Font(R.font.commissioner, FontWeight.Medium),
    Font(R.font.commissioner, FontWeight.SemiBold),
)

object KioskTextStyles {
    val otpDisplay = TextStyle(
        fontFamily = RedditMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        letterSpacing = 6.sp,
        fontFeatureSettings = "tnum",
    )

    val otpDisplayMobile = TextStyle(
        fontFamily = RedditMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 4.sp,
        fontFeatureSettings = "tnum",
    )

    val statusHeadline = TextStyle(
        fontFamily = MonaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.25).sp,
    )

    val recipientName = TextStyle(
        fontFamily = MonaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.15).sp,
    )

    val instructionLg = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    )

    val metadataMd = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    )

    val labelSm = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 1.2.sp,
    )

    val footerSm = TextStyle(
        fontFamily = RedditMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp,
    )
}

val AppTypography = Typography(
    displayLarge = KioskTextStyles.otpDisplay,
    headlineLarge = KioskTextStyles.statusHeadline,
    headlineMedium = KioskTextStyles.recipientName,
    titleMedium = KioskTextStyles.instructionLg,
    bodyLarge = KioskTextStyles.instructionLg,
    bodyMedium = KioskTextStyles.metadataMd,
    labelMedium = KioskTextStyles.labelSm,
    labelSmall = KioskTextStyles.footerSm,
)
