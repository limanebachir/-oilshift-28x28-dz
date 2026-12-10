package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core Brand Palette — Deep Petroleum Blue & Warm Amber Gold
val PetroleumDeep = Color(0xFF081624)
val PetroleumSurface = Color(0xFF0F2235)
val PetroleumCard = Color(0xFF152E47)
val PetroleumElevated = Color(0xFF1C3B5A)
val PetroleumOutline = Color(0xFF274A6B)

val PetroleumNavyLight = Color(0xFF0E3252)
val PetroleumNavyContainer = Color(0xFFD6E6F5)

val AmberGold = Color(0xFFF5A623)
val AmberGoldDeep = Color(0xFFC97A0A)
val AmberGlow = Color(0xFFFFCA6B)

val LightCanvas = Color(0xFFF4F7FA)
val LightSurface = Color(0xFFFFFFFF)
val LightCardVariant = Color(0xFFEDF2F7)
val LightOutline = Color(0xFFD2DCE6)
val LightInk = Color(0xFF0E2235)
val LightInkSecondary = Color(0xFF4F6478)

val DarkInk = Color(0xFFF3F7FB)
val DarkInkSecondary = Color(0xFF9EB5CA)

@Immutable
data class OilShiftSemanticColors(
    val workFill: Color,
    val workBorder: Color,
    val workContent: Color,
    val workAccent: Color,
    val leaveFill: Color,
    val leaveBorder: Color,
    val leaveContent: Color,
    val leaveAccent: Color,
    val religiousBadge: Color,
    val religiousFill: Color,
    val nationalBadge: Color,
    val nationalFill: Color,
    val customBadge: Color,
    val customFill: Color,
    val todayRing: Color,
    val cardElevated: Color,
    val subtleDivider: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color
)

val DarkShiftColors = OilShiftSemanticColors(
    workFill = Color(0xFF3A2815),
    workBorder = Color(0xFF8C5B23),
    workContent = Color(0xFFF7C988),
    workAccent = Color(0xFFF5A623),
    leaveFill = Color(0xFF10342C),
    leaveBorder = Color(0xFF216E5D),
    leaveContent = Color(0xFF7BE2C4),
    leaveAccent = Color(0xFF34C79B),
    religiousBadge = Color(0xFFC8A4FF),
    religiousFill = Color(0xFF2B1F42),
    nationalBadge = Color(0xFFFF8692),
    nationalFill = Color(0xFF3E1C26),
    customBadge = Color(0xFF6EC8FF),
    customFill = Color(0xFF153047),
    todayRing = Color(0xFFF5A623),
    cardElevated = Color(0xFF152E47),
    subtleDivider = Color(0xFF21405E),
    heroGradientStart = Color(0xFF0B2239),
    heroGradientEnd = Color(0xFF183D5E)
)

val LightShiftColors = OilShiftSemanticColors(
    workFill = Color(0xFFFEF1DF),
    workBorder = Color(0xFFE9BA7A),
    workContent = Color(0xFF854906),
    workAccent = Color(0xFFD67E12),
    leaveFill = Color(0xFFE4F6EF),
    leaveBorder = Color(0xFF8FD4BC),
    leaveContent = Color(0xFF0E5E46),
    leaveAccent = Color(0xFF168F6B),
    religiousBadge = Color(0xFF7649C9),
    religiousFill = Color(0xFFF1E9FF),
    nationalBadge = Color(0xFFC73848),
    nationalFill = Color(0xFFFFEBEE),
    customBadge = Color(0xFF146DA8),
    customFill = Color(0xFFE3F2FD),
    todayRing = Color(0xFF0E3252),
    cardElevated = Color(0xFFFFFFFF),
    subtleDivider = Color(0xFFDCE4EC),
    heroGradientStart = Color(0xFF0C2B47),
    heroGradientEnd = Color(0xFF1A4971)
)
