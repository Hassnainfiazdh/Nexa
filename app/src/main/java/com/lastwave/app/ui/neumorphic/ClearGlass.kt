package com.lastwave.app.ui.neumorphic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import com.lastwave.app.data.local.PlayerTheme
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalLiquidGlassBackdrop
import com.lastwave.app.ui.theme.LiquidGlassPreset
import com.lastwave.app.ui.theme.isLiquidGlassBackdropSupported
import com.lastwave.app.ui.theme.liquidGlassChrome

/** Provided by LastWaveTheme (see .nexa/nexa_theme.py) from ThemeUiState. */
val LocalPlayerTheme = staticCompositionLocalOf { PlayerTheme.NEUMORPHIC }

/**
 * Nexa liquid-glass material for player / mini-player chrome (update8).
 *
 * Style: thick transparent slab with clear white refractive rim, no chromatic colour and specular
 * border highlights (see [liquidGlassSlab]), inner controls floating inside
 * the glass — not flat frosted blur. Each button/pill is glass itself.
 *
 * When a liquid-glass backdrop is available (Android 12+, hardware
 * accelerated, not a low-RAM device) dark surfaces keep LastWave's real
 * backdrop refraction over the blurred album artwork, with the slab rim
 * drawn over it. Light mode and unsupported devices use the slab's
 * translucent body: light mode in particular must not use the stock
 * dark-glass recipe, which rendered as opaque gray discs with washed-out
 * icons over the pale background (fixed in update7, kept here).
 */
@Composable
fun Modifier.clearGlass(
    shape: Shape,
    forceDark: Boolean = false,
    strong: Boolean = false,
): Modifier {
    val dark = forceDark || LocalIsDarkTheme.current
    val backdrop = LocalLiquidGlassBackdrop.current
    return if (dark && backdrop != null && isLiquidGlassBackdropSupported()) {
        this
            .clip(shape)
            .liquidGlassChrome(
                shape = shape,
                enabled = true,
                preset = LiquidGlassPreset.PlayerControls,
                backdrop = backdrop,
                forceDark = forceDark,
            )
            .liquidGlassSlab(shape, forceDark = true, strong = strong, fill = true)
    } else {
        this.liquidGlassSlab(shape, forceDark = forceDark, strong = strong, fill = true)
    }
}
