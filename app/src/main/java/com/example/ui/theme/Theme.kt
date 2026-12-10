package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.model.AppLanguage

val LocalShiftColors = staticCompositionLocalOf { DarkShiftColors }

private val OilShiftDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = ObsidianNavy,
    primaryContainer = Color(0xFF3F2B08),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = EmeraldMint,
    onSecondary = ObsidianNavy,
    secondaryContainer = Color(0xFF0B3529),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = ElectricSkyCyan,
    onTertiary = ObsidianNavy,
    background = ObsidianNavy,
    onBackground = CrispOffWhite,
    surface = MidnightSlate,
    onSurface = CrispOffWhite,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = CoolSlate,
    surfaceContainerLowest = ObsidianNavy,
    surfaceContainerLow = Color(0xFF10192A),
    surfaceContainer = MidnightSlate,
    surfaceContainerHigh = MidnightElevated,
    outline = SlateBorderDark,
    outlineVariant = Color(0xFF1F2D45),
    error = RoseCoral,
    onError = Color.White
)

private val OilShiftLightColorScheme = lightColorScheme(
    primary = SolarAmber,
    onPrimary = ObsidianNavy,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = EmeraldMintDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = ElectricCyanDeep,
    onTertiary = Color.White,
    background = DaylightCanvas,
    onBackground = DaylightInk,
    surface = DaylightSurface,
    onSurface = DaylightInk,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = DaylightInkSecondary,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = DaylightSurface,
    surfaceContainerHigh = DaylightSurfaceVariant,
    outline = DaylightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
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
