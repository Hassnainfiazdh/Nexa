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
    val Lime = Color(0xFFB9F500)
    var OnAccent by androidx.compose.runtime.mutableStateOf(Color.White)
    fun applyMode(dark: Boolean, accent: Color) {
        BgTop = if (dark) Color(0xFF000000) else Color(0xFFD3E2F8)
        BgBottom = if (dark) Color(0xFF0B0B0E) else Color(0xFFE4ECFA)
        Surface = if (dark) Color(0xFF131316) else Color(0xFFE5ECFB)
        Highlight = if (dark) Color(0xFF2B2B31) else Color(0xFFFFFFFF)
        Shade = if (dark) Color(0xFF000000) else Color(0xFFB9C9E6)
        TextPrimary = if (dark) Color(0xFFEDEDED) else Color(0xFF5A6788)
        TextSecondary = if (dark) Color(0xFF8E8E98) else Color(0xFF93A0BE)
        OnAccent = if (dark) Color(0xFF0B1200) else Color.White
        Accent = accent
    }
    var BgTop by androidx.compose.runtime.mutableStateOf(Color(0xFFD3E2F8))
    var BgBottom by androidx.compose.runtime.mutableStateOf(Color(0xFFE4ECFA))
    var Surface by androidx.compose.runtime.mutableStateOf(Color(0xFFE5ECFB))
    var Highlight by androidx.compose.runtime.mutableStateOf(Color(0xFFFFFFFF))
    var Shade by androidx.compose.runtime.mutableStateOf(Color(0xFFB9C9E6))
    var Accent by androidx.compose.runtime.mutableStateOf(Color(0xFF5B7CF6))
    val AccentSoft: Color get() = androidx.compose.ui.graphics.lerp(Accent, Surface, 0.72f)
    var TextPrimary by androidx.compose.runtime.mutableStateOf(Color(0xFF5A6788))
    var TextSecondary by androidx.compose.runtime.mutableStateOf(Color(0xFF93A0BE))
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
        Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.lerp(NeuColors.Surface, NeuColors.Shade, 0.5f), NeuColors.Surface)),
        shape,
    )

/** App-wide Material colour scheme so every screen picks up the periwinkle palette. */
fun neuColorScheme(dark: Boolean = false): androidx.compose.material3.ColorScheme =
    if (dark) neuDarkScheme() else neuLightScheme()

/** Night theme: pure black with lime (#B9F500) highlights. */
private fun neuDarkScheme() = androidx.compose.material3.darkColorScheme(
    primary = NeuColors.Accent,
    onPrimary = Color(0xFF0B1200),
    primaryContainer = androidx.compose.ui.graphics.lerp(Color.Black, NeuColors.Accent, 0.28f),
    onPrimaryContainer = NeuColors.Accent,
    secondary = NeuColors.TextSecondary,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1C1C20),
    onSecondaryContainer = NeuColors.TextPrimary,
    tertiary = Color(0xFFD7FF5A),
    background = Color.Black,
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF1A1A1E),
    onSurfaceVariant = Color(0xFF9A9AA2),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0C),
    surfaceContainer = Color(0xFF121214),
    surfaceContainerHigh = Color(0xFF19191C),
    surfaceContainerHighest = Color(0xFF202024),
    outline = Color(0xFF5A5A62),
    outlineVariant = Color(0xFF2A2A30),
)

private fun neuLightScheme() = androidx.compose.material3.lightColorScheme(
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
