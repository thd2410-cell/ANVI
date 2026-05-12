package com.ssafy.anvi.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object AppColors {
    val background = AnviBackground
    val surface = AnviSurface
    val primary = AnviPrimary
    val primaryDark = AnviBlueDark
    val primaryTint = AnviBlueTint
    val primaryTintSoft = AnviBlueTintSoft
    val controlFill = AnviControlFill
    val controlBorder = AnviControlBorder
    val controlSuccess = AnviControlSuccess
    val cardBorder = AnviCardBorder
    val successContainer = AnviSuccessContainer
    val successContainerStrong = AnviSuccessContainerStrong
    val identitySuccessHighlight = AnviSuccessContainer
    val errorContainer = AnviErrorContainer
    val successText = AnviSuccessText
    val errorText = AnviErrorText
    val gray = AnviGray
    val progressTrack = AnviProgressTrack
    val textPrimary = AnviTextPrimary
    val textSecondary = AnviTextSecondary
    val textInverse = AnviTextInverse
}

object AppSpacing {
    val zero = 0.dp
    val xxs = 2.dp
    val xs = 4.dp
    val smPlus = 6.dp
    val sm = 8.dp
    val smMd = 10.dp
    val md = 12.dp
    val mdPlus = 14.dp
    val lg = 16.dp
    val xl = 18.dp
    val xlPlus = 20.dp
    val xxl = 22.dp
    val xxxl = 24.dp
    val xxxxl = 28.dp
    val huge = 30.dp
    val giant = 32.dp
    val section = 42.dp
}

object AppRadius {
    val xs = 9.dp
    val sm = 10.dp
    val smMd = 12.dp
    val md = 16.dp
    val mdLg = 18.dp
    val lg = 22.dp
    val xlg = 20.dp
    val xxl = 28.dp
    val identityStatus = 30.dp
    val round = 34.dp
    val xl = 44.dp
    val pill = 999.dp
}

object AppSize {
    val hairline = 1.dp
    val buttonHeight = 62.dp
    val keypadButtonHeight = 86.dp
    val backButtonSize = 44.dp
    val heroHeight = 420.dp
    val bannerPreviewHeight = 280.dp
    val heroBottomSheetHeight = 64.dp
    val heroBottomSheetOffset = 30.dp
    val contentTopPadding = 78.dp
    val contentBottomPadding = 18.dp
    val examBannerOffset = (-18).dp
    val cardHeight = 202.dp
    val statusDotSize = 28.dp
    val bannerIconSize = 56.dp
    val bannerIconMarkSize = 30.dp
    val progressHeight = 6.dp
    val progressWidth = 1.dp
    val slideTopPadding = 60.dp
    val slideBottomPadding = 74.dp
    val qrFrameRatio = 0.54f
    val qrGuideOffset = (-32).dp
}

object AppElevation {
    val none = 0.dp
    val xs = 2.dp
    val sm = 3.dp
    val md = 4.dp
    val lg = 6.dp
    val xl = 8.dp
    val xxl = 10.dp
}

object AppStroke {
    val thin = 1.dp
    val regular = 2.dp
    val medium = 4.dp
    val bold = 6.dp
}

object AppTypographyTokens {
    val sectionTitle = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold
    )
    val labelStrong = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
    val cardTitle = TextStyle(
        fontSize = 17.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.ExtraBold
    )
    val bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 18.sp
    )
    val bannerTitle = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold
    )
    val bannerBody = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp
    )
    val heroTitle = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.ExtraBold
    )
    val heroBody = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp
    )
    val screenTitle = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.ExtraBold
    )
    val bodyMedium = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold
    )
    val bodyStrong = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )
    val caption = TextStyle(
        fontSize = 11.sp
    )
}
