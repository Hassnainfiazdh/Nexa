package com.lastwave.app.ui.neumorphic

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import kotlinx.coroutines.launch
import kotlin.math.sin
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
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
    val ripple = remember { Animatable(1f) }
    val rippleScope = rememberCoroutineScope()
    if (!LocalLiquidGlass.current && !forceDark) return this
    val dark = forceDark || LocalIsDarkTheme.current
    val state = LocalRealGlassState.current
    val frostOverride = LocalGlassFrost.current
    // Full player only (update15): CLEAR glass, not frosted. Tint alpha
    // zero, frost 1.5dp, saturation 1.0 — the actual background shows
    // SHARP through each button, bending at the edges (strong
    // refraction/curve) with a bright white specular edge. No milky
    // body, no black tint, no colour/dispersion. Mini-player (no frost
    // override) keeps the tint Hassnain already liked.
    val fullPlayer = frostOverride != null
    // Water press effect (update17): ripple progress 0->1 on tap, drives
    // refraction/curve wobble + expanding ripple ring in the overlay.
    val wobble = if (fullPlayer) sin(ripple.value * Math.PI).toFloat() else 0f
    return if (state != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        this
            .shadow(
                elevation = if (fullPlayer) (if (strong) 12.dp else 7.dp) else if (strong) 8.dp else 5.dp,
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
                refraction = if (fullPlayer) (if (strong) 0.46f else 0.36f) + wobble * 0.14f
                    else if (strong) 0.30f else 0.22f
                curve = if (fullPlayer) 0.48f + wobble * 0.10f else 0.28f
                edge = if (fullPlayer) 0.10f else 0.045f
                dispersion = 0f
                saturation = if (fullPlayer) 1.0f else 1.08f
                tint = when {
                    // Clear glass: zero tint in the full player.
                    fullPlayer -> Color.Transparent
                    dark ->
                        Color.Black.copy(alpha = if (strong) 0.10f else 0.06f)
                    else ->
                        Color.White.copy(alpha = if (strong) 0.22f else 0.14f)
                }
            }
            .then(
                if (fullPlayer) Modifier.waterGlassOverlay(shape, ripple.value, dark) {
                    rippleScope.launch { ripple.snapTo(0f); ripple.animateTo(1f, tween(650)) }
                } else Modifier,
            )
    } else {
        // Fallback (pre-Android 13 / no source layer): translucent tinted
        // body + 1dp white specular border + top sheen. Readable in both
        // modes, no inner pentagon shapes.
        this
            .shadow(
                elevation = if (fullPlayer) (if (strong) 12.dp else 7.dp) else if (strong) 8.dp else 5.dp,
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
                            Color.White.copy(alpha = 0.06f),
                            Color.Transparent,
                            Color.Transparent,
                        )
                        fullPlayer -> listOf(
                            Color.White.copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.08f),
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
                        Color.White.copy(alpha = if (fullPlayer) 0.85f else if (dark) 0.65f else 0.90f),
                        Color.White.copy(alpha = 0.10f),
                        if (dark) Color.White.copy(alpha = 0.35f)
                        else Color(0xFF33415E).copy(alpha = 0.35f),
                    ),
                ),
                shape = shape,
            )
            .then(
                if (fullPlayer) Modifier.waterGlassOverlay(shape, ripple.value, dark) {
                    rippleScope.launch { ripple.snapTo(0f); ripple.animateTo(1f, tween(650)) }
                } else Modifier,
            )
    }
}


/**
 * Water-droplet / bubble overlay for full-player clear glass (update21,
 * Hassnain's AI screenshot): spherical glossy bubble — bright top-left
 * specular spot, thick bright rim edge, darker inner bottom, clear
 * transparent centre showing the background, 3D sphere depth.
 * White/black shading only, no rainbow, centre stays clear (not milky).
 * Large surfaces (artwork frame) get only a faint sheen, no bubble spot.
 */
private fun Modifier.waterGlassOverlay(
    shape: Shape,
    rippleProgress: Float,
    dark: Boolean,
    onPress: () -> Unit,
): Modifier = this
    .clip(shape)
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.pressed && !it.previousPressed }) onPress()
            }
        }
    }
    .drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val m = if (w < h) w else h
        val pill = w > h * 1.3f
        val bubble = m <= 170.dp.toPx()
        // Spherical shading: clear centre, darkening toward the rim so
        // the element reads as a sphere, not a flat disc.
        if (bubble) {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = if (dark) 0.10f else 0.05f),
                        Color.Black.copy(alpha = if (dark) 0.30f else 0.14f),
                    ),
                    center = Offset(w * 0.42f, h * 0.38f),
                    radius = m * 0.72f,
                ),
                size = Size(w, h),
            )
        }
        // Faint diagonal sheen (kept low so centre stays clear).
        drawRect(
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.9f, h * 0.9f),
            ),
        )
        // Darker inner bottom (sphere underside).
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = if (dark) 0.30f else 0.16f)),
                startY = h * 0.52f,
                endY = h,
            ),
        )
        if (bubble) {
            // Thick bright rim edge, brightest top-left / bottom-right.
            val rimWidth = m * 0.05f
            val rimBrush = Brush.sweepGradient(
                listOf(
                    Color.White.copy(alpha = if (dark) 0.55f else 0.75f),
                    Color.White.copy(alpha = if (dark) 0.95f else 1.0f),
                    Color.White.copy(alpha = if (dark) 0.35f else 0.45f),
                    Color.White.copy(alpha = if (dark) 0.75f else 0.85f),
                    Color.White.copy(alpha = if (dark) 0.55f else 0.75f),
                ),
                center = Offset(w / 2f, h / 2f),
            )
            if (pill) {
                drawRoundRect(
                    brush = rimBrush,
                    topLeft = Offset(rimWidth / 2f, rimWidth / 2f),
                    size = Size(w - rimWidth, h - rimWidth),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                    style = Stroke(width = rimWidth),
                )
            } else {
                drawOval(
                    brush = rimBrush,
                    topLeft = Offset(rimWidth / 2f, rimWidth / 2f),
                    size = Size(w - rimWidth, h - rimWidth),
                    style = Stroke(width = rimWidth),
                )
            }
            // Inner rim line for glass thickness.
            val innerInset = m * 0.075f
            if (pill) {
                drawRoundRect(
                    color = Color.White.copy(alpha = if (dark) 0.28f else 0.40f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(w - innerInset * 2f, h - innerInset * 2f),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                    style = Stroke(width = m * 0.018f),
                )
            } else {
                drawOval(
                    color = Color.White.copy(alpha = if (dark) 0.28f else 0.40f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(w - innerInset * 2f, h - innerInset * 2f),
                    style = Stroke(width = m * 0.018f),
                )
            }
            // Crescent highlight along the top edge.
            drawArc(
                color = Color.White.copy(alpha = if (dark) 0.50f else 0.65f),
                startAngle = 165f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(m * 0.10f, m * 0.10f),
                size = Size(w - m * 0.20f, h - m * 0.20f),
                style = Stroke(width = m * 0.035f),
            )
            // Bottom bounce reflection.
            drawArc(
                color = Color.White.copy(alpha = if (dark) 0.22f else 0.30f),
                startAngle = 25f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(m * 0.12f, m * 0.12f),
                size = Size(w - m * 0.24f, h - m * 0.24f),
                style = Stroke(width = m * 0.028f),
            )
            // Bright top-left specular spot (the bubble highlight).
            val spotCenter = Offset(w * (if (pill) 0.22f else 0.30f), h * 0.24f)
            drawOval(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.35f),
                        Color.Transparent,
                    ),
                    center = spotCenter,
                    radius = m * 0.30f,
                ),
                topLeft = Offset(spotCenter.x - m * 0.30f, spotCenter.y - m * 0.22f),
                size = Size(m * 0.60f, m * 0.44f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.90f),
                radius = m * 0.055f,
                center = Offset(spotCenter.x - m * 0.04f, spotCenter.y - m * 0.03f),
            )
        }
        // Water ripple rings on press.
        if (rippleProgress < 1f) {
            val fade = 1f - rippleProgress
            drawCircle(
                color = Color.White.copy(alpha = 0.35f * fade),
                radius = m * (0.15f + rippleProgress * 0.45f),
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = m * 0.03f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.20f * fade),
                radius = m * (0.05f + rippleProgress * 0.35f),
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = m * 0.02f),
            )
        }
    }
