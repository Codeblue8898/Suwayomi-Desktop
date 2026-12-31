package suwayomi.desktop.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.KomikkuThemePreset
import suwayomi.desktop.core.ThemeMode

private data class AccentPalette(
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val darkSecondary: Color,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightSecondary: Color,
)

private fun KomikkuThemePreset.palette(): AccentPalette =
    when (this) {
        KomikkuThemePreset.DEFAULT_BLUE ->
            AccentPalette(
                darkPrimary = Color(0xFF90CAF9),
                darkOnPrimary = Color(0xFF003258),
                darkContainer = Color(0xFF00497D),
                darkSecondary = Color(0xFFBBC7DB),
                lightPrimary = Color(0xFF0061A4),
                lightContainer = Color(0xFFD1E4FF),
                lightSecondary = Color(0xFF535F70),
            )

        KomikkuThemePreset.MIDNIGHT_DUSK ->
            AccentPalette(
                darkPrimary = Color(0xFFF02475),
                darkOnPrimary = Color(0xFFFFFFFF),
                darkContainer = Color(0xFF66002E),
                darkSecondary = Color(0xFFE57399),
                lightPrimary = Color(0xFFBB0054),
                lightContainer = Color(0xFFFFD9E2),
                lightSecondary = Color(0xFF74565F),
            )

        KomikkuThemePreset.STRAWBERRY_DAIQUIRI ->
            AccentPalette(
                darkPrimary = Color(0xFFFFB2B9),
                darkOnPrimary = Color(0xFF67001B),
                darkContainer = Color(0xFF91002A),
                darkSecondary = Color(0xFFE6BDBF),
                lightPrimary = Color(0xFFB61E40),
                lightContainer = Color(0xFFFFDADA),
                lightSecondary = Color(0xFF765659),
            )

        KomikkuThemePreset.TAKO ->
            AccentPalette(
                darkPrimary = Color(0xFFF3B375),
                darkOnPrimary = Color(0xFF38294E),
                darkContainer = Color(0xFF4A3B63),
                darkSecondary = Color(0xFFB4A3D0),
                lightPrimary = Color(0xFF66577E),
                lightContainer = Color(0xFFE9DDFF),
                lightSecondary = Color(0xFFD4873B),
            )

        KomikkuThemePreset.TEAL_TURQUOISE ->
            AccentPalette(
                darkPrimary = Color(0xFF40E0D0),
                darkOnPrimary = Color(0xFF003733),
                darkContainer = Color(0xFF00504A),
                darkSecondary = Color(0xFF80CBC4),
                lightPrimary = Color(0xFF006A60),
                lightContainer = Color(0xFF74F8E5),
                lightSecondary = Color(0xFF4A635F),
            )

        KomikkuThemePreset.LAVENDER ->
            AccentPalette(
                darkPrimary = Color(0xFFCBB6F8),
                darkOnPrimary = Color(0xFF321E5A),
                darkContainer = Color(0xFF493572),
                darkSecondary = Color(0xFFCDC2DB),
                lightPrimary = Color(0xFF6750A4),
                lightContainer = Color(0xFFEADDFF),
                lightSecondary = Color(0xFF625B71),
            )

        KomikkuThemePreset.MONOCHROME ->
            AccentPalette(
                darkPrimary = Color(0xFFE0E0E0),
                darkOnPrimary = Color(0xFF141414),
                darkContainer = Color(0xFF333333),
                darkSecondary = Color(0xFFB0B0B0),
                lightPrimary = Color(0xFF222222),
                lightContainer = Color(0xFFE0E0E0),
                lightSecondary = Color(0xFF555555),
            )
    }

private fun buildColorScheme(
    mode: ThemeMode,
    preset: KomikkuThemePreset,
): ColorScheme {
    val p = preset.palette()
    return when (mode) {
        ThemeMode.LIGHT ->
            lightColorScheme(
                primary = p.lightPrimary,
                onPrimary = Color.White,
                primaryContainer = p.lightContainer,
                onPrimaryContainer = Color(0xFF1A1C1E),
                secondary = p.lightSecondary,
                background = Color(0xFFF6F7FA),
                surface = Color.White,
                surfaceVariant = Color(0xFFE8ECF3),
                onBackground = Color(0xFF1A1C22),
                onSurface = Color(0xFF1A1C22),
                onSurfaceVariant = Color(0xFF5A6270),
            )

        ThemeMode.AMOLED ->
            darkColorScheme(
                primary = p.darkPrimary,
                onPrimary = p.darkOnPrimary,
                primaryContainer = p.darkContainer,
                onPrimaryContainer = Color.White,
                secondary = p.darkSecondary,
                background = Color(0xFF000000),
                surface = Color(0xFF0C0C0E),
                surfaceVariant = Color(0xFF18191F),
                onBackground = Color(0xFFECEEF4),
                onSurface = Color(0xFFECEEF4),
                onSurfaceVariant = Color(0xFFA0A6B4),
            )

        ThemeMode.DARK ->
            darkColorScheme(
                primary = p.darkPrimary,
                onPrimary = p.darkOnPrimary,
                primaryContainer = p.darkContainer,
                onPrimaryContainer = Color.White,
                secondary = p.darkSecondary,
                background = Color(0xFF121318),
                surface = Color(0xFF1A1C24),
                surfaceVariant = Color(0xFF252834),
                onBackground = Color(0xFFE6E8EE),
                onSurface = Color(0xFFE6E8EE),
                onSurfaceVariant = Color(0xFFA7B0C0),
            )
    }
}

@Composable
fun SuwayomiDesktopTheme(content: @Composable () -> Unit) {
    val scheme = buildColorScheme(DesktopPreferences.themeMode, DesktopPreferences.themePreset)
    MaterialTheme(
        colorScheme = scheme,
        content = content,
    )
}
