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

private fun Outline.slabPath(): Path = Path().apply {
    when (val outline = this@slabPath) {
        is Outline.Rectangle -> addRect(outline.rect)
        is Outline.Rounded -> addRoundRect(outline.roundRect)
        is Outline.Generic -> addPath(outline.path)
    }
}

/**
 * Nexa liquid-glass slab material (update8), modelled on the reference
 * dashboard Hassnain sent: a thick transparent pane with real depth, a
 * bright refractive rim carrying a subtle rainbow chromatic edge, specular
 * highlights along the border, a see-through tinted body and inner elements
 * floating inside the glass. This is deliberately NOT flat frosted blur:
 * the body stays translucent and the edge does the work.
 *
 * Applied per element (each button/pill itself is glass, never one solid
 * capsule/disc around the controls). The rim is drawn over the content, so
 * it stays visible even when a caller paints an accent tint inside.
 *
 * Light mode keeps a translucent-white body with a defined slate/chromatic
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
    val dark = forceDark || LocalIsDarkTheme.current
    val chromaticAlpha = if (dark) 0.95f else 0.80f
    val chromatic = listOf(
        Color(0xFF7DE8FF).copy(alpha = chromaticAlpha),
        Color(0xFF8FA8FF).copy(alpha = chromaticAlpha),
        Color(0xFFFF9DE2).copy(alpha = chromaticAlpha),
        Color(0xFFFFE29D).copy(alpha = chromaticAlpha),
        Color(0xFF9DFFC4).copy(alpha = chromaticAlpha),
        Color(0xFF7DE8FF).copy(alpha = chromaticAlpha),
    )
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
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (strong) 0.62f else 0.50f),
                            Color.White.copy(alpha = if (strong) 0.34f else 0.24f),
                            Color(0xFFB9C9E6).copy(alpha = 0.20f),
                        ),
                    )
                }
                drawPath(path, body)
                // Sheen: light catching the top face of the pane.
                clipPath(path) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.30f else 0.40f),
                            0.45f to Color.Transparent,
                        ),
                        size = size,
                    )
                }
            }
            drawContent()
            // Refractive rim: chromatic sweep under a specular highlight,
            // then a scaled inner stroke for slab thickness/depth.
            val rimWidth = (if (strong) 4.2f else 3.2f).dp.toPx()
            // Outer refractive glow so the slab edge reads thick, not a hairline.
            drawPath(
                path = path,
                brush = Brush.sweepGradient(
                    colors = chromatic.map { it.copy(alpha = it.alpha * 0.35f) },
                    center = Offset(size.width / 2f, size.height / 2f),
                ),
                style = Stroke(width = rimWidth * 2.2f),
            )
            drawPath(
                path = path,
                brush = Brush.sweepGradient(
                    colors = chromatic,
                    center = Offset(size.width / 2f, size.height / 2f),
                ),
                style = Stroke(width = rimWidth),
            )
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.85f else 0.95f),
                        Color.White.copy(alpha = 0.08f),
                        if (dark) {
                            Color.White.copy(alpha = 0.38f)
                        } else {
                            Color(0xFF5A6788).copy(alpha = 0.42f)
                        },
                        Color.White.copy(alpha = if (dark) 0.55f else 0.70f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                ),
                style = Stroke(width = rimWidth * 0.65f),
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
                        color = Color.White.copy(alpha = if (dark) 0.45f else 0.50f),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }
            }
        }
}
