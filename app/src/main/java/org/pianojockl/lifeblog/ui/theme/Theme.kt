package org.pianojockl.lifeblog.ui.theme

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import org.pianojockl.lifeblog.data.AppThemeMode

data class CatppuccinPalette(
    val base: Color,
    val mantle: Color,
    val crust: Color,
    val surface0: Color,
    val surface1: Color,
    val surface2: Color,
    val overlay0: Color,
    val overlay1: Color,
    val overlay2: Color,
    val text: Color,
    val subtext0: Color,
    val subtext1: Color,
    val rosewater: Color,
    val flamingo: Color,
    val pink: Color,
    val mauve: Color,
    val red: Color,
    val maroon: Color,
    val peach: Color,
    val yellow: Color,
    val green: Color,
    val teal: Color,
    val sky: Color,
    val sapphire: Color,
    val blue: Color,
    val lavender: Color,
)

private fun c(hex: Long): Color = Color(0xFF000000L or hex)

object Catppuccin {
    val mocha = CatppuccinPalette(
        base = c(0x1E1E2E), mantle = c(0x181825), crust = c(0x11111B),
        surface0 = c(0x313244), surface1 = c(0x45475A), surface2 = c(0x585B70),
        overlay0 = c(0x6C7086), overlay1 = c(0x7F849C), overlay2 = c(0x9399B2),
        text = c(0xCDD6F4), subtext0 = c(0xA6ADC8), subtext1 = c(0xBAC2DE),
        rosewater = c(0xF5E0DC), flamingo = c(0xF2CDCD), pink = c(0xF5C2E7),
        mauve = c(0xCBA6F7), red = c(0xF38BA8), maroon = c(0xEBA0AC),
        peach = c(0xFAB387), yellow = c(0xF9E2AF), green = c(0xA6E3A1),
        teal = c(0x94E2D5), sky = c(0x89DCEB), sapphire = c(0x74C7EC),
        blue = c(0x89B4FA), lavender = c(0xB4BEFE),
    )
    val latte = CatppuccinPalette(
        base = c(0xEFF1F5), mantle = c(0xE6E9EF), crust = c(0xDCE0E8),
        surface0 = c(0xCCD0DA), surface1 = c(0xBCC0CC), surface2 = c(0xACB0BE),
        overlay0 = c(0x9CA0B0), overlay1 = c(0x8C8FA1), overlay2 = c(0x7C7F93),
        text = c(0x4C4F69), subtext0 = c(0x6C6F85), subtext1 = c(0x5C5F77),
        rosewater = c(0xDC8A78), flamingo = c(0xDD7878), pink = c(0xEA76CB),
        mauve = c(0x8839EF), red = c(0xD20F39), maroon = c(0xE64553),
        peach = c(0xFE640B), yellow = c(0xDF8E1D), green = c(0x40A02B),
        teal = c(0x179299), sky = c(0x04A5E5), sapphire = c(0x209FB5),
        blue = c(0x1E66F5), lavender = c(0x7287FD),
    )
}

private val LifeblogShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LifeblogTheme(
    mode: AppThemeMode = AppThemeMode.SYSTEM,
    systemDark: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = when (mode) {
        AppThemeMode.SYSTEM -> if (systemDark) Catppuccin.mocha else Catppuccin.latte
        AppThemeMode.LATTE -> Catppuccin.latte
        AppThemeMode.MOCHA -> Catppuccin.mocha
    }
    val dark = palette != Catppuccin.latte
    val accent = palette.mauve
    val onAccent = if (dark) palette.crust else palette.base
    val scheme = if (dark) {
        darkColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = palette.surface0, onPrimaryContainer = palette.text,
            secondary = palette.blue, onSecondary = onAccent,
            secondaryContainer = palette.surface0, onSecondaryContainer = palette.text,
            tertiary = palette.pink, onTertiary = onAccent,
            tertiaryContainer = palette.surface0, onTertiaryContainer = palette.text,
            background = palette.base, onBackground = palette.text,
            surface = palette.base, onSurface = palette.text,
            surfaceVariant = palette.surface0, onSurfaceVariant = palette.subtext0,
            surfaceTint = Color.Transparent,
            inverseSurface = palette.text, inverseOnSurface = palette.base,
            error = palette.red, onError = palette.crust,
            errorContainer = palette.surface1, onErrorContainer = palette.red,
            outline = palette.overlay0, outlineVariant = palette.surface1,
            surfaceBright = palette.surface1, surfaceDim = palette.mantle,
            surfaceContainerLowest = palette.crust, surfaceContainerLow = palette.mantle,
            surfaceContainer = palette.mantle, surfaceContainerHigh = palette.surface0,
            surfaceContainerHighest = palette.surface1,
        )
    } else {
        lightColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = palette.surface0, onPrimaryContainer = palette.text,
            secondary = palette.blue, onSecondary = onAccent,
            secondaryContainer = palette.surface0, onSecondaryContainer = palette.text,
            tertiary = palette.pink, onTertiary = onAccent,
            tertiaryContainer = palette.surface0, onTertiaryContainer = palette.text,
            background = palette.base, onBackground = palette.text,
            surface = palette.base, onSurface = palette.text,
            surfaceVariant = palette.mantle, onSurfaceVariant = palette.subtext0,
            surfaceTint = Color.Transparent,
            inverseSurface = palette.text, inverseOnSurface = palette.base,
            error = palette.red, onError = palette.base,
            errorContainer = palette.surface0, onErrorContainer = palette.red,
            outline = palette.overlay0, outlineVariant = palette.surface1,
            surfaceBright = palette.base, surfaceDim = palette.mantle,
            surfaceContainerLowest = palette.base, surfaceContainerLow = palette.mantle,
            surfaceContainer = palette.mantle, surfaceContainerHigh = palette.surface0,
            surfaceContainerHighest = palette.surface1,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = LocalActivity.current
        SideEffect {
            activity?.window?.let { window ->
                window.statusBarColor = palette.base.toArgb()
                window.navigationBarColor = palette.base.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    MaterialTheme(colorScheme = scheme, shapes = LifeblogShapes, content = content)
}
