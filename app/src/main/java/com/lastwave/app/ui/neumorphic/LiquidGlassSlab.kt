package com.lastwave.app.ui.neumorphic

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalLiquidGlass

private fun Outline.slabPath(): Path = Path().apply {
    when (val outline = this@slabPath) {
        is Outline.Rectangle -> addRect(outline.rect)
        is Outline.Rounded -> addRoundRect(outline.roundRect)
        is Outline.Generic -> addPath(outline.path)
    }
}

/**
 * DEPRECATED update12: painted slab layer removed from every surface.
 * Real glass is now fletchmckee liquid via [clearGlass] (same material as
 * navigation). This file is kept only because snapshot pushes cannot
 * delete files; do not use.
 *
 * Nexa liquid-glass slab material (update8), modelled on the reference
 * dashboard Hassnain sent: a thick transparent pane with real depth, a
 * bright clear/white specular refractive rim, no chromatic colour, specular
 * highlights along the border, a see-through tinted body and inner elements
 * floating inside the glass. This is deliberately NOT flat frosted blur:
 * the body stays translucent and the edge does the work.
 *
 * Applied per element (each button/pill itself is glass, never one solid
 * capsule/disc around the controls). The rim is drawn over the content, so
 * it stays visible even when a caller paints an accent tint inside.
 *
 * Light mode keeps a translucent-white body with a defined neutral slate
 * rim and dark icon/text tints from the palette, so it never washes out
 * into the opaque gray discs of the pre-update7 recipe. Dark mode uses a
 * faint white body over black/artwork with a brighter rim.
 *
 * [fill] = false adds only depth + rim over an existing glass/backdrop
 * surface (navigation rail, artwork frame, backdrop-refraction controls).
 */
@Composable
fun Modifier.liquidGlassSlab(
    shape: Shape,
    forceDark: Boolean = false,
    strong: Boolean = false,
    fill: Boolean = true,
): Modifier {
    // Respect the toggles at the material level: no Liquid Glass and no
    // Clear Glass player (forceDark) means no slab rim anywhere, even from
    // callers that apply the slab unconditionally (navigation).
    if (!LocalLiquidGlass.current && !forceDark) return this
    val dark = forceDark || LocalIsDarkTheme.current
    // Update11: NO chromatic/rainbow rim at all (Hassnain correction,
    // 2026-12-30: reference reel has no colorful borders). Rim is a
    // clear/white specular refractive edge only; light mode gets a
    // neutral slate edge for definition. Zero color dispersion.
    return this
        .shadow(
            elevation = if (strong) 10.dp else 6.dp,
            shape = shape,
            clip = false,
            ambientColor = if (dark) Color.Black else Color(0xFF8FA5CC),
            spotColor = if (dark) Color.Black else Color(0xFF8FA5CC),
        )
        .drawWithContent {
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = outline.slabPath()
            if (fill) {
                val body = if (dark) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (strong) 0.16f else 0.10f),
                            Color.White.copy(alpha = if (strong) 0.05f else 0.03f),
                            Color.Black.copy(alpha = 0.04f),
                        ),
                    )
                } else {
                    // Tinted slate-blue body, opaque enough that dark icons
                    // and text stay readable over scrolling content, still
                    // see-through at the edges.
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFE8EFFA).copy(alpha = if (strong) 0.88f else 0.80f),
                            Color(0xFFC9D8F2).copy(alpha = if (strong) 0.72f else 0.62f),
                            Color(0xFF9FB6DE).copy(alpha = 0.55f),
                        ),
                    )
                }
                drawPath(path, body)
                // Sheen: light catching the top face of the pane.
                clipPath(path) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.22f else 0.32f),
                            0.45f to Color.Transparent,
                        ),
                        size = size,
                    )
                }
            }
            drawContent()
            // Refractive rim: clear specular highlight,
            // then a scaled inner stroke for slab thickness/depth.
            val rimWidth = (if (strong) 2.2f else 1.6f).dp.toPx()
            // Faint clear halo so the thick edge catches light.
            drawPath(
                path = path,
                color = Color.White.copy(alpha = if (dark) 0.10f else 0.18f),
                style = Stroke(width = rimWidth * 1.8f),
            )
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.75f else 0.90f),
                        Color.White.copy(alpha = 0.08f),
                        if (dark) {
                            Color.White.copy(alpha = 0.38f)
                        } else {
                            Color(0xFF33415E).copy(alpha = 0.55f)
                        },
                        Color.White.copy(alpha = if (dark) 0.45f else 0.60f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                ),
                style = Stroke(width = rimWidth * 0.8f),
            )
            if (size.minDimension > 28.dp.toPx()) {
                withTransform({
                    scale(
                        scaleX = 0.94f,
                        scaleY = 0.88f,
                        pivot = Offset(size.width / 2f, size.height / 2f),
                    )
                }) {
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = if (dark) 0.30f else 0.35f),
                        style = Stroke(width = 1.0.dp.toPx()),
                    )
                }
            }
        }
}
