package com.lastwave.app.ui.neumorphic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.lastwave.app.data.local.PlayerTheme
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalLiquidGlassBackdrop
import com.lastwave.app.ui.theme.LiquidGlassPreset
import com.lastwave.app.ui.theme.isLiquidGlassBackdropSupported
import com.lastwave.app.ui.theme.liquidGlassChrome

/** Provided by LastWaveTheme (see .nexa/nexa_theme.py) from ThemeUiState. */
val LocalPlayerTheme = staticCompositionLocalOf { PlayerTheme.NEUMORPHIC }

/**
 * iOS 27-style clear-glass material for Nexa player chrome.
 *
 * When a liquid-glass backdrop is available (Android 12+, hardware
 * accelerated, not a low-RAM device) this delegates to LastWave's interactive
 * glass (blur + refraction + specular highlight) over whatever the caller
 * captured as the backdrop source — in the full player that is the blurred
 * album artwork. Otherwise it falls back to a translucent frosted fill with
 * a specular edge gradient, so the player still reads as glass on older
 * Android versions instead of collapsing to opaque neumorphic surfaces.
 */
@Composable
fun Modifier.clearGlass(
    shape: Shape,
    forceDark: Boolean = false,
    strong: Boolean = false,
): Modifier {
    val dark = forceDark || LocalIsDarkTheme.current
    val backdrop = LocalLiquidGlassBackdrop.current
    val specular = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.55f else 0.85f),
            Color.White.copy(alpha = if (dark) 0.10f else 0.25f),
            Color.White.copy(alpha = if (dark) 0.28f else 0.45f),
        ),
    )
    // Light mode: the stock PlayerControls glass recipe forces dark-glass
    // styling, which renders as opaque gray discs over the pale neumorphic
    // background with washed-out icons. Over a flat light background there is
    // nothing to refract, so each button gets a frosted translucent-white
    // glass fill with a specular top edge and a defined slate rim instead;
    // icons/text keep dark tints and stay readable. Dark / Clear Glass keep
    // the real backdrop glass below, which already looks right.
    if (!dark) {
        val fill = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (strong) 0.72f else 0.58f),
                Color.White.copy(alpha = if (strong) 0.42f else 0.30f),
            ),
        )
        val rim = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.95f),
                Color(0xFF5A6788).copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.55f),
            ),
        )
        return this
            .shadow(
                elevation = if (strong) 8.dp else 5.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0xFF8FA5CC),
                spotColor = Color(0xFF8FA5CC),
            )
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, rim, shape)
    }
    return if (backdrop != null && isLiquidGlassBackdropSupported()) {
        this
            .clip(shape)
            .liquidGlassChrome(
                shape = shape,
                enabled = true,
                preset = LiquidGlassPreset.PlayerControls,
                backdrop = backdrop,
                forceDark = forceDark,
            )
            .border(1.dp, specular, shape)
    } else {
        val fill = if (dark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (strong) 0.24f else 0.16f),
                    Color.White.copy(alpha = if (strong) 0.10f else 0.06f),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (strong) 0.62f else 0.48f),
                    Color.White.copy(alpha = if (strong) 0.34f else 0.24f),
                ),
            )
        }
        this
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, specular, shape)
    }
}

