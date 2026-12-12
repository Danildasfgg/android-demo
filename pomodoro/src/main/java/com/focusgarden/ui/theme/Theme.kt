package com.focusgarden.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

data class PaletteDef(
    val id: String,
    val name: String,
    val emoji: String,
    val light: ColorScheme,
    val dark: ColorScheme,
)

private fun h(hue: Float, s: Float, l: Float) = Color.hsl(((hue % 360f) + 360f) % 360f, s, l)

fun schemeForHue(hue: Float, dark: Boolean): ColorScheme =
    if (dark) darkColorScheme(
        primary = h(hue, 0.6f, 0.78f),
        onPrimary = h(hue, 0.7f, 0.18f),
        primaryContainer = h(hue, 0.5f, 0.32f),
        onPrimaryContainer = h(hue, 0.6f, 0.9f),
        secondary = h(hue, 0.3f, 0.75f),
        onSecondary = h(hue, 0.4f, 0.2f),
        secondaryContainer = h(hue, 0.25f, 0.3f),
        onSecondaryContainer = h(hue, 0.3f, 0.9f),
        tertiary = h(hue + 40f, 0.45f, 0.75f),
        onTertiary = h(hue + 40f, 0.5f, 0.2f),
        tertiaryContainer = h(hue + 40f, 0.35f, 0.32f),
        onTertiaryContainer = h(hue + 40f, 0.4f, 0.9f),
        background = h(hue, 0.22f, 0.08f),
        onBackground = h(hue, 0.15f, 0.92f),
        surface = h(hue, 0.22f, 0.08f),
        onSurface = h(hue, 0.15f, 0.92f),
        surfaceVariant = h(hue, 0.15f, 0.26f),
        onSurfaceVariant = h(hue, 0.1f, 0.8f),
        outline = h(hue, 0.1f, 0.6f),
    )
    else lightColorScheme(
        primary = h(hue, 0.5f, 0.4f),
        onPrimary = Color.White,
        primaryContainer = h(hue, 0.7f, 0.9f),
        onPrimaryContainer = h(hue, 0.6f, 0.15f),
        secondary = h(hue + 30f, 0.3f, 0.4f),
        onSecondary = Color.White,
        secondaryContainer = h(hue + 30f, 0.5f, 0.88f),
        onSecondaryContainer = h(hue + 30f, 0.4f, 0.16f),
        tertiary = h(hue - 60f, 0.4f, 0.45f),
        onTertiary = Color.White,
        tertiaryContainer = h(hue - 60f, 0.5f, 0.88f),
        onTertiaryContainer = h(hue - 60f, 0.45f, 0.15f),
        background = h(hue, 0.3f, 0.98f),
        onBackground = h(hue, 0.3f, 0.12f),
        surface = h(hue, 0.3f, 0.98f),
        onSurface = h(hue, 0.3f, 0.12f),
        surfaceVariant = h(hue, 0.2f, 0.9f),
        onSurfaceVariant = h(hue, 0.15f, 0.35f),
        outline = h(hue, 0.1f, 0.5f),
    )

val Palettes = listOf(
    PaletteDef("lavender", "Лаванда", "💜", schemeForHue(262f, false), schemeForHue(262f, true)),
    PaletteDef("mint", "Мята", "🌿", schemeForHue(150f, false), schemeForHue(150f, true)),
    PaletteDef("sunset", "Закат", "🌅", schemeForHue(18f, false), schemeForHue(18f, true)),
    PaletteDef("ocean", "Океан", "🌊", schemeForHue(205f, false), schemeForHue(205f, true)),
    PaletteDef("honey", "Мёд", "🍯", schemeForHue(42f, false), schemeForHue(42f, true)),
    PaletteDef("storm", "Гроза", "⛈️", schemeForHue(230f, false), schemeForHue(230f, true)),
)

fun paletteById(id: String): PaletteDef = Palettes.firstOrNull { it.id == id } ?: Palettes[0]

@Composable
fun FocusGardenTheme(
    themeId: String,
    customHue: Float,
    dynamicColor: Boolean,
    darkMode: Int,
    content: @Composable () -> Unit,
) {
    val dark = when (darkMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        themeId == "custom" -> schemeForHue(customHue, dark)
        else -> {
            val p = paletteById(themeId)
            if (dark) p.dark else p.light
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
