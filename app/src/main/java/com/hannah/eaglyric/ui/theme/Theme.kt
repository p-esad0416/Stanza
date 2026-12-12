package com.hannah.eaglyric.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class EaglyricPalette(
    val canvasWarm: Color,
    val surfaceWhite: Color,
    val surfaceMuted: Color,
    val borderHairline: Color,
    val borderStrong: Color,
    val inkCharcoal: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val joyfulBg: Color,
    val joyfulInk: Color,
    val joyfulBorder: Color,
    val solemnBg: Color,
    val solemnInk: Color,
    val solemnBorder: Color,
    val readyBg: Color,
    val readyInk: Color,
    val readyBorder: Color,
    val dangerBg: Color,
    val dangerInk: Color,
    val dangerBorder: Color
)

private val LightEaglyricPalette = EaglyricPalette(
    canvasWarm = Color(0xFFF7F6F3),
    surfaceWhite = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF1EFEA),
    borderHairline = Color(0xFFEAEAEA),
    borderStrong = Color(0xFFDAD7D0),
    inkCharcoal = Color(0xFF111111),
    inkSecondary = Color(0xFF424548),
    inkMuted = Color(0xFF5E5D59),
    joyfulBg = Color(0xFFFBF3DB),
    joyfulInk = Color(0xFF7A5100),
    joyfulBorder = Color(0xFFEEDEA9),
    solemnBg = Color(0xFFE1F3FE),
    solemnInk = Color(0xFF1F6C9F),
    solemnBorder = Color(0xFFC1E2F8),
    readyBg = Color(0xFFEDF3EC),
    readyInk = Color(0xFF346538),
    readyBorder = Color(0xFFCFE2CC),
    dangerBg = Color(0xFFFDEBEC),
    dangerInk = Color(0xFF9F2F2D),
    dangerBorder = Color(0xFFF5CCCE)
)

private val DarkEaglyricPalette = EaglyricPalette(
    canvasWarm = Color(0xFF121211),
    surfaceWhite = Color(0xFF1B1B19),
    surfaceMuted = Color(0xFF232320),
    borderHairline = Color(0xFF2B2B28),
    borderStrong = Color(0xFF3B3A36),
    inkCharcoal = Color(0xFFF2F0EB),
    inkSecondary = Color(0xFFC2BFB8),
    inkMuted = Color(0xFF94918A),
    joyfulBg = Color(0xFF2B2311),
    joyfulInk = Color(0xFFF0CB75),
    joyfulBorder = Color(0xFF47391B),
    solemnBg = Color(0xFF132533),
    solemnInk = Color(0xFF8CCBF4),
    solemnBorder = Color(0xFF203D54),
    readyBg = Color(0xFF16291A),
    readyInk = Color(0xFF8ED495),
    readyBorder = Color(0xFF24452B),
    dangerBg = Color(0xFF301718),
    dangerInk = Color(0xFFF49492),
    dangerBorder = Color(0xFF4F2426)
)

val LocalEaglyricPalette = staticCompositionLocalOf { LightEaglyricPalette }

object EaglyricColors {
    val CanvasWarm: Color @Composable get() = LocalEaglyricPalette.current.canvasWarm
    val SurfaceWhite: Color @Composable get() = LocalEaglyricPalette.current.surfaceWhite
    val SurfaceMuted: Color @Composable get() = LocalEaglyricPalette.current.surfaceMuted
    val BorderHairline: Color @Composable get() = LocalEaglyricPalette.current.borderHairline
    val BorderStrong: Color @Composable get() = LocalEaglyricPalette.current.borderStrong

    val InkCharcoal: Color @Composable get() = LocalEaglyricPalette.current.inkCharcoal
    val InkSecondary: Color @Composable get() = LocalEaglyricPalette.current.inkSecondary
    val InkMuted: Color @Composable get() = LocalEaglyricPalette.current.inkMuted

    val JoyfulBg: Color @Composable get() = LocalEaglyricPalette.current.joyfulBg
    val JoyfulInk: Color @Composable get() = LocalEaglyricPalette.current.joyfulInk
    val JoyfulBorder: Color @Composable get() = LocalEaglyricPalette.current.joyfulBorder

    val SolemnBg: Color @Composable get() = LocalEaglyricPalette.current.solemnBg
    val SolemnInk: Color @Composable get() = LocalEaglyricPalette.current.solemnInk
    val SolemnBorder: Color @Composable get() = LocalEaglyricPalette.current.solemnBorder

    val ReadyBg: Color @Composable get() = LocalEaglyricPalette.current.readyBg
    val ReadyInk: Color @Composable get() = LocalEaglyricPalette.current.readyInk
    val ReadyBorder: Color @Composable get() = LocalEaglyricPalette.current.readyBorder

    val DangerBg: Color @Composable get() = LocalEaglyricPalette.current.dangerBg
    val DangerInk: Color @Composable get() = LocalEaglyricPalette.current.dangerInk
    val DangerBorder: Color @Composable get() = LocalEaglyricPalette.current.dangerBorder

    // Stage Dark Palette (Live Leading Mode — always high-contrast stage dark)
    val StageCanvas = Color(0xFF101010)
    val StageSurface = Color(0xFF18181A)
    val StageSurfaceElevated = Color(0xFF222225)
    val StageBorder = Color(0xFF2E2E32)
    val StageInkPrimary = Color(0xFFF7F6F3)
    val StageInkMuted = Color(0xFFA2A09B)
    val StageJoyfulAccent = Color(0xFFE7C568)
    val StageSolemnAccent = Color(0xFF83C5E8)
}

private val LightColorScheme = lightColorScheme(
    primary = LightEaglyricPalette.inkCharcoal,
    onPrimary = LightEaglyricPalette.surfaceWhite,
    primaryContainer = LightEaglyricPalette.surfaceMuted,
    onPrimaryContainer = LightEaglyricPalette.inkCharcoal,
    secondary = LightEaglyricPalette.inkSecondary,
    onSecondary = LightEaglyricPalette.surfaceWhite,
    background = LightEaglyricPalette.canvasWarm,
    onBackground = LightEaglyricPalette.inkCharcoal,
    surface = LightEaglyricPalette.surfaceWhite,
    onSurface = LightEaglyricPalette.inkCharcoal,
    surfaceVariant = LightEaglyricPalette.surfaceMuted,
    onSurfaceVariant = LightEaglyricPalette.inkMuted,
    outline = LightEaglyricPalette.borderHairline,
    outlineVariant = LightEaglyricPalette.borderStrong,
    error = LightEaglyricPalette.dangerInk,
    onError = LightEaglyricPalette.surfaceWhite
)

private val AppDarkColorScheme = darkColorScheme(
    primary = DarkEaglyricPalette.inkCharcoal,
    onPrimary = DarkEaglyricPalette.canvasWarm,
    primaryContainer = DarkEaglyricPalette.surfaceMuted,
    onPrimaryContainer = DarkEaglyricPalette.inkCharcoal,
    secondary = DarkEaglyricPalette.inkSecondary,
    onSecondary = DarkEaglyricPalette.canvasWarm,
    background = DarkEaglyricPalette.canvasWarm,
    onBackground = DarkEaglyricPalette.inkCharcoal,
    surface = DarkEaglyricPalette.surfaceWhite,
    onSurface = DarkEaglyricPalette.inkCharcoal,
    surfaceVariant = DarkEaglyricPalette.surfaceMuted,
    onSurfaceVariant = DarkEaglyricPalette.inkMuted,
    outline = DarkEaglyricPalette.borderHairline,
    outlineVariant = DarkEaglyricPalette.borderStrong,
    error = DarkEaglyricPalette.dangerInk,
    onError = DarkEaglyricPalette.canvasWarm
)

private val StageDarkColorScheme = darkColorScheme(
    primary = EaglyricColors.StageInkPrimary,
    onPrimary = EaglyricColors.StageCanvas,
    background = EaglyricColors.StageCanvas,
    onBackground = EaglyricColors.StageInkPrimary,
    surface = EaglyricColors.StageSurface,
    onSurface = EaglyricColors.StageInkPrimary,
    surfaceVariant = EaglyricColors.StageSurfaceElevated,
    onSurfaceVariant = EaglyricColors.StageInkMuted,
    outline = EaglyricColors.StageBorder
)

val EaglyricTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun EaglyricTheme(
    darkTheme: Boolean = false,
    stageDark: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme || stageDark) DarkEaglyricPalette else LightEaglyricPalette

    val colorScheme = when {
        stageDark -> StageDarkColorScheme
        darkTheme -> AppDarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalEaglyricPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EaglyricTypography,
            content = content
        )
    }
}
