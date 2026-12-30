package com.focusguard.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Semantic colors from FocusGuard Material 3 Design System (focusguard_design_system.md).
 */
data class FocusSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val studyPurple: Color,
    val studyPurpleContainer: Color,
    val onStudyPurpleContainer: Color,
    val cardBorder: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color
)

val LightFocusSemanticColors = FocusSemanticColors(
    success = Color(0xFF0F766E),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFCCFBF1),
    onSuccessContainer = Color(0xFF115E59),
    warning = Color(0xFFB45309),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    studyPurple = Color(0xFF712AE2),
    studyPurpleContainer = Color(0xFF8A4CFC),
    onStudyPurpleContainer = Color(0xFFFFFBFF),
    cardBorder = Color(0xFFC3C6D7),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF3F3FE)
)

val DarkFocusSemanticColors = FocusSemanticColors(
    success = Color(0xFF5EEAD4),
    onSuccess = Color(0xFF042F2E),
    successContainer = Color(0xFF134E4A),
    onSuccessContainer = Color(0xFFCCFBF1),
    warning = Color(0xFFFCD34D),
    onWarning = Color(0xFF451A03),
    warningContainer = Color(0xFF78350F),
    onWarningContainer = Color(0xFFFEF3C7),
    studyPurple = Color(0xFFD2BBFF),
    studyPurpleContainer = Color(0xFF6001D1),
    onStudyPurpleContainer = Color(0xFFC9AEFF),
    cardBorder = Color(0xFF434655),
    surfaceCard = Color(0xFF191B23),
    surfaceSubtle = Color(0xFF1D1F27)
)

val LocalFocusSemanticColors = staticCompositionLocalOf { LightFocusSemanticColors }

private val FocusLightColorScheme = lightColorScheme(
    primary = Color(0xFF004AC6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2563EB),
    onPrimaryContainer = Color(0xFFEEEFFF),
    secondary = Color(0xFF712AE2),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF8A4CFC),
    onSecondaryContainer = Color(0xFFFFFBFF),
    tertiary = Color(0xFF943700),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBC4800),
    onTertiaryContainer = Color(0xFFFFEDE6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF191B23),
    surface = Color(0xFFFAF8FF),
    onSurface = Color(0xFF191B23),
    surfaceVariant = Color(0xFFDFE1F4),
    onSurfaceVariant = Color(0xFF434655),
    outline = Color(0xFF737686),
    outlineVariant = Color(0xFFC3C6D7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FE),
    surfaceContainer = Color(0xFFEDEDF9),
    surfaceContainerHigh = Color(0xFFE7E7F3),
    surfaceContainerHighest = Color(0xFFE1E2ED),
    inverseSurface = Color(0xFF2E3039),
    inverseOnSurface = Color(0xFFF0F0FB),
    inversePrimary = Color(0xFFB4C5FF)
)

private val FocusDarkColorScheme = darkColorScheme(
    primary = Color(0xFFB4C5FF),
    onPrimary = Color(0xFF002A78),
    primaryContainer = Color(0xFF2563EB),
    onPrimaryContainer = Color(0xFFEEEFFF),
    secondary = Color(0xFFD2BBFF),
    onSecondary = Color(0xFF3F008E),
    secondaryContainer = Color(0xFF6001D1),
    onSecondaryContainer = Color(0xFFC9AEFF),
    tertiary = Color(0xFFFFB596),
    onTertiary = Color(0xFF581E00),
    tertiaryContainer = Color(0xFFBC4800),
    onTertiaryContainer = Color(0xFFFFEDE6),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF11131B),
    onBackground = Color(0xFFE1E2ED),
    surface = Color(0xFF11131B),
    onSurface = Color(0xFFE1E2ED),
    surfaceVariant = Color(0xFF434655),
    onSurfaceVariant = Color(0xFFC3C6D7),
    outline = Color(0xFF8D90A0),
    outlineVariant = Color(0xFF434655),
    surfaceContainerLowest = Color(0xFF0C0E16),
    surfaceContainerLow = Color(0xFF191B23),
    surfaceContainer = Color(0xFF1D1F27),
    surfaceContainerHigh = Color(0xFF282A32),
    surfaceContainerHighest = Color(0xFF32343D),
    inverseSurface = Color(0xFFE1E2ED),
    inverseOnSurface = Color(0xFF2E3039),
    inversePrimary = Color(0xFF0053DB)
)

private val FocusTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

private val FocusShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FocusGuardTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FocusDarkColorScheme else FocusLightColorScheme
    val semantics = if (darkTheme) DarkFocusSemanticColors else LightFocusSemanticColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalFocusSemanticColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FocusTypography,
            shapes = FocusShapes,
            content = content
        )
    }
}

object FocusTheme {
    val semantics: FocusSemanticColors
        @Composable get() = LocalFocusSemanticColors.current
}
