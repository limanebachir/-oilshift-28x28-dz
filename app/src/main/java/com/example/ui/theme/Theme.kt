package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.model.AppLanguage

val LocalShiftColors = staticCompositionLocalOf { DarkShiftColors }

private val OilShiftDarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = Color(0xFF1F1200),
    primaryContainer = Color(0xFF47300C),
    onPrimaryContainer = AmberGlow,
    secondary = Color(0xFF34C79B),
    onSecondary = Color(0xFF00241A),
    secondaryContainer = Color(0xFF103A30),
    onSecondaryContainer = Color(0xFF8FF2D4),
    tertiary = Color(0xFF79B8F3),
    onTertiary = Color(0xFF06213A),
    background = PetroleumDeep,
    onBackground = DarkInk,
    surface = PetroleumSurface,
    onSurface = DarkInk,
    surfaceVariant = PetroleumCard,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = PetroleumDeep,
    surfaceContainerLow = PetroleumSurface,
    surfaceContainer = PetroleumCard,
    surfaceContainerHigh = PetroleumElevated,
    outline = PetroleumOutline,
    outlineVariant = Color(0xFF1D3A55),
    error = Color(0xFFFF7A85),
    onError = Color(0xFF3D060D)
)

private val OilShiftLightColorScheme = lightColorScheme(
    primary = PetroleumNavyLight,
    onPrimary = Color.White,
    primaryContainer = PetroleumNavyContainer,
    onPrimaryContainer = PetroleumNavyLight,
    secondary = Color(0xFF168F6B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F4E9),
    onSecondaryContainer = Color(0xFF0A4734),
    tertiary = AmberGoldDeep,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightCardVariant,
    onSurfaceVariant = LightInkSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF9FBFD),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightCardVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE3EAF1),
    error = Color(0xFFC73848),
    onError = Color.White
)

private val OilShiftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OilShiftTheme(
    darkTheme: Boolean = true,
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) OilShiftDarkColorScheme else OilShiftLightColorScheme
    val shiftColors = if (darkTheme) DarkShiftColors else LightShiftColors
    val typography = buildOilShiftTypography(isArabic = language == AppLanguage.AR)
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalShiftColors provides shiftColors,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = OilShiftShapes,
            content = content
        )
    }
}
