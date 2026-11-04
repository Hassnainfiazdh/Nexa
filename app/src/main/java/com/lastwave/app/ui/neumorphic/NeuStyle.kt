package com.lastwave.app.ui.neumorphic

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Colour tokens taken from the reference screenshot (soft periwinkle neumorphism). */
object NeuColors {
    val BgTop = Color(0xFFD3E2F8)
    val BgBottom = Color(0xFFE4ECFA)
    val Surface = Color(0xFFE5ECFB)
    val Highlight = Color(0xFFFFFFFF)
    val Shade = Color(0xFFB9C9E6)
    val Accent = Color(0xFF5B7CF6)
    val AccentSoft = Color(0xFFCFD9F6)
    val TextPrimary = Color(0xFF5A6788)
    val TextSecondary = Color(0xFF93A0BE)
}

val NeuBackground: Brush
    get() = Brush.verticalGradient(listOf(NeuColors.BgTop, NeuColors.BgBottom))

private fun Outline.toComposePath(): Path = Path().apply {
    when (val o = this@toComposePath) {
        is Outline.Rectangle -> addRect(o.rect)
        is Outline.Rounded -> addRoundRect(o.roundRect)
        is Outline.Generic -> addPath(o.path)
    }
}

/** Raised neumorphic surface: white glow top-left, soft blue-grey shadow bottom-right. */
fun Modifier.neuRaised(
    shape: Shape,
    elevation: Dp = 10.dp,
    fill: Color = NeuColors.Surface,
): Modifier = this.drawBehind {
    val e = elevation.toPx()
    val outline = shape.createOutline(size, layoutDirection, this)
    val native = outline.toComposePath().asAndroidPath()
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            maskFilter = BlurMaskFilter(e, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.nativeCanvas.save()
        canvas.nativeCanvas.translate(e * 0.7f, e * 0.7f)
        paint.color = NeuColors.Shade.toArgb()
        canvas.nativeCanvas.drawPath(native, paint)
        canvas.nativeCanvas.restore()
        canvas.nativeCanvas.save()
        canvas.nativeCanvas.translate(-e * 0.7f, -e * 0.7f)
        paint.color = NeuColors.Highlight.toArgb()
        canvas.nativeCanvas.drawPath(native, paint)
        canvas.nativeCanvas.restore()
    }
    drawOutline(outline, fill)
}

/** Subtle "pressed in" tile used for the active row in the track list. */
fun Modifier.neuInset(shape: Shape): Modifier = this
    .clip(shape)
    .background(
        Brush.horizontalGradient(listOf(Color(0xFFD5DEF5), Color(0xFFE6ECFA))),
        shape,
    )
