package com.sergram.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    AMOLED("Midnight"),
    LIGHT("Light")
}

enum class AccentStyle(val label: String) {
    SAPPHIRE("Sapphire"),
    CRIMSON("Crimson")
}

@Immutable
data class SerGramExtendedColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassBorder: Color,
    val heroTop: Color,
    val heroBottom: Color,
    val activeGreen: Color,
    val cautionAmber: Color,
    val dangerRed: Color,
    val pluginViolet: Color,
    val inheritedCyan: Color
)

val LocalSerGramColors = staticCompositionLocalOf {
    SerGramExtendedColors(
        isDark = true,
        glassSurface = ObsidianSurface.copy(alpha = 0.88f),
        glassBorder = Color.White.copy(alpha = 0.08f),
        heroTop = SapphireDeep,
        heroBottom = ObsidianBg,
        activeGreen = StatusActive,
        cautionAmber = StatusCaution,
        dangerRed = StatusDanger,
        pluginViolet = StatusPlugin,
        inheritedCyan = StatusInherited
    )
}

private val SerGramShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

private fun buildColorScheme(mode: ThemeMode, accent: AccentStyle): ColorScheme {
    val primary = if (accent == AccentStyle.SAPPHIRE) SapphirePrimary else CrimsonAccent
    val primaryGlow = if (accent == AccentStyle.SAPPHIRE) SapphireGlow else CrimsonGlow
    val secondary = if (accent == AccentStyle.SAPPHIRE) CrimsonAccent else SapphirePrimary
    val containerDark = if (accent == AccentStyle.SAPPHIRE) SapphireContainerDark else CrimsonContainerDark
    val containerLight = if (accent == AccentStyle.SAPPHIRE) SapphireContainerLight else CrimsonContainerLight

    return when (mode) {
        ThemeMode.DARK -> darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = containerDark,
            onPrimaryContainer = primaryGlow,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = if (accent == AccentStyle.SAPPHIRE) CrimsonContainerDark else SapphireContainerDark,
            onSecondaryContainer = if (accent == AccentStyle.SAPPHIRE) CrimsonGlow else SapphireGlow,
            background = ObsidianBg,
            onBackground = OnDarkPrimary,
            surface = ObsidianSurface,
            onSurface = OnDarkPrimary,
            surfaceVariant = ObsidianSurfaceHigh,
            onSurfaceVariant = OnDarkSecondary,
            surfaceContainerLowest = ObsidianBg,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceHigh,
            surfaceContainerHigh = ObsidianSurfaceHighest,
            surfaceContainerHighest = Color(0xFF28344B),
            outline = ObsidianOutline,
            outlineVariant = ObsidianOutline.copy(alpha = 0.6f),
            error = StatusDanger,
            onError = Color.White
        )

        ThemeMode.AMOLED -> darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = containerDark,
            onPrimaryContainer = primaryGlow,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = if (accent == AccentStyle.SAPPHIRE) CrimsonContainerDark else SapphireContainerDark,
            onSecondaryContainer = if (accent == AccentStyle.SAPPHIRE) CrimsonGlow else SapphireGlow,
            background = AmoledBg,
            onBackground = OnDarkPrimary,
            surface = AmoledSurface,
            onSurface = OnDarkPrimary,
            surfaceVariant = AmoledSurfaceHigh,
            onSurfaceVariant = OnDarkSecondary,
            surfaceContainerLowest = AmoledBg,
            surfaceContainerLow = AmoledSurface,
            surfaceContainer = AmoledSurfaceHigh,
            surfaceContainerHigh = AmoledSurfaceHighest,
            surfaceContainerHighest = Color(0xFF202A3C),
            outline = Color(0xFF222C3F),
            outlineVariant = Color(0xFF1A2232),
            error = StatusDanger,
            onError = Color.White
        )

        ThemeMode.LIGHT -> lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = containerLight,
            onPrimaryContainer = if (accent == AccentStyle.SAPPHIRE) Color(0xFF003D82) else Color(0xFF8E0022),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = if (accent == AccentStyle.SAPPHIRE) CrimsonContainerLight else SapphireContainerLight,
            onSecondaryContainer = if (accent == AccentStyle.SAPPHIRE) Color(0xFF8E0022) else Color(0xFF003D82),
            background = LightBg,
            onBackground = OnLightPrimary,
            surface = LightSurface,
            onSurface = OnLightPrimary,
            surfaceVariant = LightSurfaceHigh,
            onSurfaceVariant = OnLightSecondary,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = LightSurface,
            surfaceContainer = LightSurfaceHigh,
            surfaceContainerHigh = LightSurfaceHighest,
            surfaceContainerHighest = Color(0xFFD1DCEB),
            outline = LightOutline,
            outlineVariant = LightOutline.copy(alpha = 0.6f),
            error = StatusDanger,
            onError = Color.White
        )
    }
}

@Composable
fun SerGramTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentStyle: AccentStyle = AccentStyle.SAPPHIRE,
    content: @Composable () -> Unit
) {
    val isDark = themeMode != ThemeMode.LIGHT
    val colorScheme = buildColorScheme(themeMode, accentStyle)
    val extended = when (themeMode) {
        ThemeMode.DARK -> SerGramExtendedColors(
            isDark = true,
            glassSurface = ObsidianSurface.copy(alpha = 0.86f),
            glassBorder = Color.White.copy(alpha = 0.08f),
            heroTop = if (accentStyle == AccentStyle.SAPPHIRE) SapphireDeep else Color(0xFF280710),
            heroBottom = ObsidianBg,
            activeGreen = StatusActive,
            cautionAmber = StatusCaution,
            dangerRed = StatusDanger,
            pluginViolet = StatusPlugin,
            inheritedCyan = StatusInherited
        )
        ThemeMode.AMOLED -> SerGramExtendedColors(
            isDark = true,
            glassSurface = AmoledSurface.copy(alpha = 0.92f),
            glassBorder = Color.White.copy(alpha = 0.1f),
            heroTop = if (accentStyle == AccentStyle.SAPPHIRE) Color(0xFF041022) else Color(0xFF1D050B),
            heroBottom = AmoledBg,
            activeGreen = StatusActive,
            cautionAmber = StatusCaution,
            dangerRed = StatusDanger,
            pluginViolet = StatusPlugin,
            inheritedCyan = StatusInherited
        )
        ThemeMode.LIGHT -> SerGramExtendedColors(
            isDark = false,
            glassSurface = Color.White.copy(alpha = 0.9f),
            glassBorder = Color(0xFF0E1726).copy(alpha = 0.07f),
            heroTop = if (accentStyle == AccentStyle.SAPPHIRE) Color(0xFFDCEBFF) else Color(0xFFFFE2E8),
            heroBottom = LightBg,
            activeGreen = Color(0xFF15803D),
            cautionAmber = Color(0xFFB45309),
            dangerRed = Color(0xFFDC2626),
            pluginViolet = Color(0xFF7C3AED),
            inheritedCyan = Color(0xFF0284C7)
        )
    }

    CompositionLocalProvider(LocalSerGramColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SerGramTypography,
            shapes = SerGramShapes,
            content = content
        )
    }
}
