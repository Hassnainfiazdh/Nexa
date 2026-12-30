package com.lastwave.app.ui.neumorphic

import android.os.Build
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lastwave.app.data.local.PlayerTheme
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalLiquidGlass
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid

/** Provided by LastWaveTheme (see .nexa/nexa_theme.py) from ThemeUiState. */
val LocalPlayerTheme = staticCompositionLocalOf { PlayerTheme.NEUMORPHIC }

/**
 * Real liquid-glass source for Nexa surfaces (update12).
 *
 * This is the SAME material the navigation rail uses
 * (io.github.fletchmckee.liquid): a `liquefiable` source layer records the
 * background, and each glass element samples it with the `liquid` modifier,
 * so the backdrop genuinely bends/refracts at the element's edges.
 * Hassnain pointed out navigation looked right while the player did not:
 * the player was using Kyant backdrop lens + a painted slab rim, which
 * produced pentagon/octagon shapes inside buttons. That fake layer is gone.
 *
 * Providers:
 * - Full player: NeuNowPlaying records its own background layer.
 * - Mini-player: PlayerHost records the app content layer.
 * Null (or pre-Android 13, where the liquid shader cannot run) falls back
 * to a clean translucent tint + white specular border — no painted inner
 * shapes, no chromatic colour.
 */
val LocalRealGlassState = staticCompositionLocalOf<LiquidState?> { null }

/** Extra frost for full-player glass only (update13); mini-player keeps null. */
val LocalGlassFrost = staticCompositionLocalOf<Dp?> { null }

@Composable
fun realGlassAvailable(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LocalRealGlassState.current != null

/**
 * Clear liquid glass for one element (each button/pill itself, never one
 * solid capsule around controls). Clear/white specular edge, see-through
 * body, background bends at the edges, zero rainbow/dispersion.
 *
 * [forceDark] = Clear Glass player theme: glass applies even if the
 * app-wide Liquid Glass toggle is off, styled for dark artwork backdrop.
 * Otherwise the Liquid Glass toggle gates the material: off = plain
 * neumorphic surface from the caller, no glass here.
 */
@Composable
fun Modifier.clearGlass(
    shape: Shape,
    forceDark: Boolean = false,
    strong: Boolean = false,
): Modifier {
    if (!LocalLiquidGlass.current && !forceDark) return this
    val dark = forceDark || LocalIsDarkTheme.current
    val state = LocalRealGlassState.current
    val frostOverride = LocalGlassFrost.current
    // Full player only (update14): completely transparent glass. Body
    // tint alpha near zero — no black/dark overlay — so the actual page
    // background shows through, defined only by refraction, white
    // specular edge and sheen. Mini-player (no frost override) keeps
    // the tint Hassnain already liked.
    val fullPlayer = frostOverride != null
    return if (state != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        this
            .shadow(
                elevation = if (strong) 8.dp else 5.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.22f),
            )
            .liquid(state) {
                this.shape = shape
                // Clear droplet glass (NOREAL/ali.builds.things refs):
                // almost no frost, real edge refraction, white edge.
                // Full player provides LocalGlassFrost: frosted clear glass
                // over the player background, no album image in controls.
                frost = frostOverride ?: if (strong) 2.dp else 1.dp
                refraction = if (strong) 0.30f else 0.22f
                curve = 0.28f
                edge = if (fullPlayer) 0.06f else 0.045f
                dispersion = 0f
                saturation = if (fullPlayer) 1.02f else 1.08f
                tint = when {
                    // Tiny white lift only, so frosted glass reads
                    // lighter than the background behind it, never black.
                    fullPlayer ->
                        Color.White.copy(alpha = if (strong) 0.05f else 0.03f)
                    dark ->
                        Color.Black.copy(alpha = if (strong) 0.10f else 0.06f)
                    else ->
                        Color.White.copy(alpha = if (strong) 0.22f else 0.14f)
                }
            }
    } else {
        // Fallback (pre-Android 13 / no source layer): translucent tinted
        // body + 1dp white specular border + top sheen. Readable in both
        // modes, no inner pentagon shapes.
        this
            .shadow(
                elevation = if (strong) 8.dp else 5.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.22f),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    when {
                        // Full player fallback: near-transparent, actual
                        // page background visible through the element.
                        fullPlayer && dark -> listOf(
                            Color.White.copy(alpha = if (strong) 0.10f else 0.07f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Transparent,
                        )
                        fullPlayer -> listOf(
                            Color.White.copy(alpha = if (strong) 0.38f else 0.30f),
                            Color.White.copy(alpha = if (strong) 0.24f else 0.18f),
                        )
                        dark -> listOf(
                            Color.White.copy(alpha = if (strong) 0.18f else 0.12f),
                            Color.White.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.10f),
                        )
                        else -> listOf(
                            Color.White.copy(alpha = if (strong) 0.72f else 0.60f),
                            Color.White.copy(alpha = if (strong) 0.48f else 0.38f),
                        )
                    },
                ),
                shape,
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.65f else 0.90f),
                        Color.White.copy(alpha = 0.10f),
                        if (dark) Color.White.copy(alpha = 0.35f)
                        else Color(0xFF33415E).copy(alpha = 0.35f),
                    ),
                ),
                shape = shape,
            )
    }
}
