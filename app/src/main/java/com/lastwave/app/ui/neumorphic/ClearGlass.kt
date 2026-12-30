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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
            .then(if (fullPlayer) Modifier.waterGlassOverlay(shape, ripple.value) {
                    rippleScope.launch { ripple.snapTo(0f); ripple.animateTo(1f, tween(650)) }
                } else Modifier)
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
            .then(if (fullPlayer) Modifier.waterGlassOverlay(shape, ripple.value) {
                    rippleScope.launch { ripple.snapTo(0f); ripple.animateTo(1f, tween(650)) }
                } else Modifier)
    }
}

/**
 * Glossy 3D finish for full-player clear glass (update16): specular arc
 * along the top edge, soft inner shadow along the bottom, diagonal sheen.
 * Pure white/black highlights only — body stays clear (tint zero, frost
 * 1.5dp), no milky fill, no colour/dispersion, background sharp through.
 */
private fun Modifier.waterGlassOverlay(
    shape: Shape,
    rippleProgress: Float,
    onPress: () -> Unit,
): Modifier = this
    // Observe presses without consuming them: clickable still fires,
    // existing haptics unchanged.
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.changedToDown() }) onPress()
            }
        }
    }
    .graphicsLayer {
        val w = sin(rippleProgress * Math.PI).toFloat()
        scaleX = 1f + w * 0.03f
        scaleY = 1f - w * 0.02f
    }
    .drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    clipPath(path) {
        drawRect(
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.04f),
                    Color.Transparent,
                ),
                start = Offset.Zero,
                end = Offset(size.width * 0.9f, size.height * 0.9f),
            ),
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.16f)),
                startY = size.height * 0.55f,
                endY = size.height,
            ),
        )
        // Diagonal specular light streak across the glass (reel ref).
        drawRect(
            brush = Brush.linearGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.05f),
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
                start = Offset(size.width * 0.15f, 0f),
                end = Offset(size.width * 0.85f, size.height),
            ),
        )
        // Glowing corners: radial white light top-left / bottom-right.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.08f),
                radius = size.minDimension * 0.55f,
            ),
            radius = size.minDimension * 0.55f,
            center = Offset(size.width * 0.12f, size.height * 0.08f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.9f, size.height * 0.95f),
                radius = size.minDimension * 0.5f,
            ),
            radius = size.minDimension * 0.5f,
            center = Offset(size.width * 0.9f, size.height * 0.95f),
        )
        // Water ripple ring expanding from centre on press.
        if (rippleProgress < 1f) {
            val r = rippleProgress * size.maxDimension * 0.72f
            drawCircle(
                color = Color.White.copy(alpha = (1f - rippleProgress) * 0.55f),
                radius = r,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = (1f - rippleProgress) * 0.30f),
                radius = r * 0.62f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx()),
            )
        }
    }
    val inset = 1.2.dp.toPx()
    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
    drawArc(
        brush = Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.05f),
            ),
        ),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = 1.6.dp.toPx()),
    )
    drawArc(
        color = Color.White.copy(alpha = 0.28f),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = 1.dp.toPx()),
    )
}
