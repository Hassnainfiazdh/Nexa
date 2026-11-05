package com.lastwave.app.ui.neumorphic

import android.graphics.BlurMaskFilter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

object NeuColors {
    val BgTop = Color(0xFFD3E2F8)
    val BgBottom = Color(0xFFE4ECFA)
    val Surface = Color(0xFFE5ECFB)
    val Highlight = Color(0xFFFFFFFF)
    val Shade = Color(0xFFB9C9E6)
    var Accent by androidx.compose.runtime.mutableStateOf(Color(0xFF5B7CF6))
    val AccentSoft: Color get() = androidx.compose.ui.graphics.lerp(Accent, Surface, 0.72f)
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

fun Modifier.neuInset(shape: Shape): Modifier = this
    .clip(shape)
    .background(
        Brush.horizontalGradient(listOf(Color(0xFFD5DEF5), Color(0xFFE6ECFA))),
        shape,
    )

/** App-wide Material colour scheme so every screen picks up the periwinkle palette. */
fun neuColorScheme() = androidx.compose.material3.lightColorScheme(
    primary = NeuColors.Accent,
    onPrimary = Color.White,
    primaryContainer = NeuColors.AccentSoft,
    onPrimaryContainer = NeuColors.TextPrimary,
    secondary = NeuColors.TextSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9E3F8),
    onSecondaryContainer = NeuColors.TextPrimary,
    tertiary = Color(0xFF8A7CF6),
    background = Color(0xFFDCE7FA),
    onBackground = NeuColors.TextPrimary,
    surface = NeuColors.Surface,
    onSurface = NeuColors.TextPrimary,
    surfaceVariant = Color(0xFFD9E3F8),
    onSurfaceVariant = NeuColors.TextSecondary,
    surfaceContainerLowest = Color(0xFFEFF4FD),
    surfaceContainerLow = Color(0xFFE9F0FC),
    surfaceContainer = NeuColors.Surface,
    surfaceContainerHigh = Color(0xFFDDE6F8),
    surfaceContainerHighest = Color(0xFFD5E0F6),
    outline = NeuColors.TextSecondary,
    outlineVariant = Color(0xFFC3D0EA),
)
