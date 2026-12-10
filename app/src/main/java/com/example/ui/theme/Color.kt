package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// World-Class Dark Palette — Inspired by Whoop, Garmin & Linear
val ObsidianNavy = Color(0xFF0B1120)      // App Background
val MidnightSlate = Color(0xFF162033)     // Elevated Cards & Calendar Container
val MidnightElevated = Color(0xFF1E2B44)  // Subtle elevated surfaces / chips
val SlateBorderDark = Color(0xFF26334D)   // Subtle card borders

val SolarAmber = Color(0xFFF59E0B)        // Work Shift & Primary CTA
val SolarAmberLight = Color(0xFFFBBF24)   // Soft highlight
val SolarAmberDeep = Color(0xFFD97706)    // Daylight work accent

val EmeraldMint = Color(0xFF10B981)       // Leave / Rest Shift
val EmeraldMintDeep = Color(0xFF059669)   // Daylight rest accent

val ElectricSkyCyan = Color(0xFF38BDF8)   // Today's Date Highlight Ring
val ElectricCyanDeep = Color(0xFF0284C7)  // Daylight Today's Ring

val RoseCoral = Color(0xFFF43F5E)         // National Holidays
val RoyalViolet = Color(0xFFA855F7)       // Religious Holidays

val CrispOffWhite = Color(0xFFF8FAFC)     // Dark Mode Primary Typography / Light Mode Canvas
val CoolSlate = Color(0xFF94A3B8)         // Dark Mode Subtitles

// High-Contrast Daylight Palette (Readable under bright outdoor sunlight)
val DaylightCanvas = Color(0xFFF8FAFC)
val DaylightSurface = Color(0xFFFFFFFF)
val DaylightSurfaceVariant = Color(0xFFF1F5F9)
val DaylightBorder = Color(0xFFCBD5E1)
val DaylightInk = Color(0xFF0F172A)
val DaylightInkSecondary = Color(0xFF475569)

// Legacy aliases kept for brand art compatibility
val PetroleumDeep = ObsidianNavy
val PetroleumElevated = MidnightSlate
val AmberGold = SolarAmber
val AmberGlow = SolarAmberLight

@Immutable
data class OilShiftSemanticColors(
    val workFill: Color,
    val workBorder: Color,
    val workContent: Color,
    val workAccent: Color,
    val workBadgeFill: Color,
    val leaveFill: Color,
    val leaveBorder: Color,
    val leaveContent: Color,
    val leaveAccent: Color,
    val leaveBadgeFill: Color,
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
    workFill = SolarAmber.copy(alpha = 0.16f),
    workBorder = SolarAmber.copy(alpha = 0.42f),
    workContent = Color(0xFFFDE68A),
    workAccent = SolarAmber,
    workBadgeFill = SolarAmber.copy(alpha = 0.24f),
    leaveFill = EmeraldMint.copy(alpha = 0.16f),
    leaveBorder = EmeraldMint.copy(alpha = 0.42f),
    leaveContent = Color(0xFFA7F3D0),
    leaveAccent = EmeraldMint,
    leaveBadgeFill = EmeraldMint.copy(alpha = 0.24f),
    religiousBadge = RoyalViolet,
    religiousFill = RoyalViolet.copy(alpha = 0.18f),
    nationalBadge = RoseCoral,
    nationalFill = RoseCoral.copy(alpha = 0.18f),
    customBadge = ElectricSkyCyan,
    customFill = ElectricSkyCyan.copy(alpha = 0.18f),
    todayRing = ElectricSkyCyan,
    cardElevated = MidnightSlate,
    subtleDivider = SlateBorderDark,
    heroGradientStart = Color(0xFF111B2E),
    heroGradientEnd = Color(0xFF1B2B46)
)

val LightShiftColors = OilShiftSemanticColors(
    workFill = Color(0xFFFEF3C7),
    workBorder = Color(0xFFF59E0B).copy(alpha = 0.55f),
    workContent = Color(0xFF92400E),
    workAccent = SolarAmberDeep,
    workBadgeFill = Color(0xFFFDE68A),
    leaveFill = Color(0xFFD1FAE5),
    leaveBorder = Color(0xFF10B981).copy(alpha = 0.55f),
    leaveContent = Color(0xFF065F46),
    leaveAccent = EmeraldMintDeep,
    leaveBadgeFill = Color(0xFFA7F3D0),
    religiousBadge = Color(0xFF9333EA),
    religiousFill = Color(0xFFF3E8FF),
    nationalBadge = Color(0xFFE11D48),
    nationalFill = Color(0xFFFFE4E6),
    customBadge = ElectricCyanDeep,
    customFill = Color(0xFFE0F2FE),
    todayRing = ElectricCyanDeep,
    cardElevated = DaylightSurface,
    subtleDivider = DaylightBorder,
    heroGradientStart = Color(0xFF0F172A),
    heroGradientEnd = Color(0xFF1E293B)
)
