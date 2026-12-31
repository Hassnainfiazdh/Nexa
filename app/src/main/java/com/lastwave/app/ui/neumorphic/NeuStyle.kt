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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lastwave.app.data.repository.ThemeUiState

object NeuColors {
    val Lime = Color(0xFFB9F500)
    var OnAccent by androidx.compose.runtime.mutableStateOf(Color.White)
    fun applyMode(
        dark: Boolean,
        accent: Color,
        amoled: Boolean = false,
        legacyScheme: androidx.compose.material3.ColorScheme? = null,
    ) {
        BgTop = if (dark) Color(0xFF000000) else Color(0xFFD3E2F8)
        BgBottom = if (dark) Color(0xFF0B0B0E) else Color(0xFFE4ECFA)
        Surface = if (dark) Color(0xFF131316) else Color(0xFFE5ECFB)
        Highlight = if (dark) Color(0xFF2B2B31) else Color(0xFFFFFFFF)
        Shade = if (dark) Color(0xFF000000) else Color(0xFFB9C9E6)
        TextPrimary = if (dark) Color(0xFFEDEDED) else Color(0xFF2F3D5C)
        TextSecondary = if (dark) Color(0xFF8E8E98) else Color(0xFF55648A)
        if (legacyScheme != null) {
            // Legacy colours win for surfaces/background/text; the Signature
            // accent (lime in dark) is kept. See applyNexaTheme precedence.
            BgTop = legacyScheme.background
            BgBottom = legacyScheme.surface
            Surface = legacyScheme.surfaceContainer
            Highlight = androidx.compose.ui.graphics.lerp(Surface, Color.White, if (dark) 0.16f else 0.45f)
            Shade = androidx.compose.ui.graphics.lerp(Surface, Color.Black, if (dark) 0.55f else 0.18f)
            TextPrimary = legacyScheme.onSurface
            TextSecondary = legacyScheme.onSurfaceVariant
        }
        if (dark && amoled) {
            BgTop = Color.Black
            BgBottom = Color.Black
            Surface = Color(0xFF050505)
            Highlight = Color(0xFF1C1C20)
            Shade = Color.Black
        }
        Accent = accent
        OnAccent = if (accent.luminance() > 0.32f) Color(0xFF0B1200) else Color.White
    }

    /** Signature theme off: neumorphic surfaces follow the resolved upstream
     *  scheme, so Dynamic Color / accent presets / AMOLED / legacy colours /
     *  Dynamic Now Playing all visibly drive the player and app chrome. */
    fun applyFromScheme(scheme: androidx.compose.material3.ColorScheme, dark: Boolean) {
        BgTop = scheme.background
        BgBottom = scheme.surface
        Surface = scheme.surfaceContainer
        Highlight = androidx.compose.ui.graphics.lerp(Surface, Color.White, if (dark) 0.16f else 0.45f)
        Shade = androidx.compose.ui.graphics.lerp(Surface, Color.Black, if (dark) 0.55f else 0.18f)
        TextPrimary = scheme.onSurface
        TextSecondary = scheme.onSurfaceVariant
        Accent = scheme.primary
        OnAccent = scheme.onPrimary
    }
    var BgTop by androidx.compose.runtime.mutableStateOf(Color(0xFFD3E2F8))
    var BgBottom by androidx.compose.runtime.mutableStateOf(Color(0xFFE4ECFA))
    var Surface by androidx.compose.runtime.mutableStateOf(Color(0xFFE5ECFB))
    var Highlight by androidx.compose.runtime.mutableStateOf(Color(0xFFFFFFFF))
    var Shade by androidx.compose.runtime.mutableStateOf(Color(0xFFB9C9E6))
    var Accent by androidx.compose.runtime.mutableStateOf(Color(0xFF5B7CF6))
    val AccentSoft: Color get() = androidx.compose.ui.graphics.lerp(Accent, Surface, 0.72f)
    var TextPrimary by androidx.compose.runtime.mutableStateOf(Color(0xFF2F3D5C))
    var TextSecondary by androidx.compose.runtime.mutableStateOf(Color(0xFF55648A))
    /** All Glass/Minty Mint: flat opaque app surfaces, no blurred shadows. */
    var Flat by androidx.compose.runtime.mutableStateOf(false)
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
): Modifier = if (NeuColors.Flat) {
    // Flat themes: plain opaque fill. BlurMaskFilter shadows per list card
    // were the Home scroll lag (10-12fps); glass lives in the player only.
    this.background(fill.copy(alpha = 1f), shape)
} else this.drawBehind {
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
fun neuColorScheme(
    dark: Boolean = false,
    amoled: Boolean = false,
    liquidGlass: Boolean = false,
    legacyScheme: androidx.compose.material3.ColorScheme? = null,
): androidx.compose.material3.ColorScheme {
    var scheme = if (dark) neuDarkScheme() else neuLightScheme()
    if (legacyScheme != null) {
        scheme = scheme.copy(
            background = legacyScheme.background,
            onBackground = legacyScheme.onBackground,
            surface = legacyScheme.surface,
            onSurface = legacyScheme.onSurface,
            surfaceVariant = legacyScheme.surfaceVariant,
            onSurfaceVariant = legacyScheme.onSurfaceVariant,
            surfaceContainerLowest = legacyScheme.surfaceContainerLowest,
            surfaceContainerLow = legacyScheme.surfaceContainerLow,
            surfaceContainer = legacyScheme.surfaceContainer,
            surfaceContainerHigh = legacyScheme.surfaceContainerHigh,
            surfaceContainerHighest = legacyScheme.surfaceContainerHighest,
            outline = legacyScheme.outline,
            outlineVariant = legacyScheme.outlineVariant,
        )
    }
    if (dark && amoled) {
        scheme = scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceVariant = Color(0xFF0A0A0A),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color.Black,
            surfaceContainer = Color(0xFF050505),
            surfaceContainerHigh = Color(0xFF0A0A0A),
            surfaceContainerHighest = Color(0xFF101012),
        )
    }
    if (liquidGlass) {
        // Translucent containers so Liquid Glass chrome/cards actually read as
        // glass over the neumorphic background instead of opaque slabs.
        scheme = scheme.copy(
            surfaceContainerLow = scheme.surfaceContainerLow.copy(alpha = 0.72f),
            surfaceContainer = scheme.surfaceContainer.copy(alpha = 0.78f),
            surfaceContainerHigh = scheme.surfaceContainerHigh.copy(alpha = 0.82f),
            surfaceContainerHighest = scheme.surfaceContainerHighest.copy(alpha = 0.86f),
        )
    }
    return scheme
}

/**
 * Single precedence point for Nexa vs upstream colour settings:
 * 1. Nexa Signature Theme ON  -> neumorphic palette + lime (dark) accent.
 *    Dynamic Color / accent presets / Dynamic Now Playing are suppressed
 *    (the settings UI already turns Signature off when those are picked).
 *    AMOLED still forces pure-black surfaces; Legacy Colours still swaps
 *    surface/background/text tones to the upstream Material You tones.
 * 2. Signature OFF -> the fully resolved upstream scheme is used as-is
 *    (Dynamic Color, manual accent, monochrome, AMOLED, legacy colours and
 *    Dynamic Now Playing all apply), and neumorphic surfaces derive from it.
 */
fun applyNexaTheme(state: ThemeUiState, isDark: Boolean): androidx.compose.material3.ColorScheme {
    val base = if (isDark) state.darkColorScheme else state.lightColorScheme
    if (state.playerTheme == com.lastwave.app.data.local.PlayerTheme.TOTAL_GLASS || state.playerTheme == com.lastwave.app.data.local.PlayerTheme.MINTY_MINT) {
        val minty = state.playerTheme == com.lastwave.app.data.local.PlayerTheme.MINTY_MINT
        // TOTAL GLASS takeover: every surface (home/library/lists/settings/
        // nav/mini-player) becomes clear glass over a deep gradient; turning
        // it off restores the previous theme exactly. White edge, clear
        // body, no colorful borders, not frosted/plastic.
        val accent = if (state.mode == com.lastwave.app.data.local.AccentMode.MANUAL) {
            runCatching { Color(android.graphics.Color.parseColor(state.accentColorHex)) }.getOrNull()
        } else null
        val acc = if (minty) Color(0xFF6DE7C1) else accent ?: if (isDark) NeuColors.Lime else base.primary
        NeuColors.applyMode(isDark, acc, amoled = false, legacyScheme = null)
        if (isDark) {
            NeuColors.BgTop = Color(0xFF14171F); NeuColors.BgBottom = Color(0xFF07090D)
            NeuColors.Surface = Color(0xFF1A1E27); NeuColors.Highlight = NeuColors.Surface
            NeuColors.Shade = NeuColors.Surface
            NeuColors.TextPrimary = Color.White; NeuColors.TextSecondary = Color(0xB3FFFFFF)
        } else {
            NeuColors.BgTop = Color(0xFFE8EEF7); NeuColors.BgBottom = Color(0xFFD6E0F0)
            NeuColors.Surface = Color(0xFFF2F5FA); NeuColors.Highlight = NeuColors.Surface
            NeuColors.Shade = NeuColors.Surface
            NeuColors.TextPrimary = Color(0xFF14181F); NeuColors.TextSecondary = Color(0x99000000)
        }
        if (minty) {
            if (isDark) { NeuColors.BgTop = Color(0xFF0D6E5D); NeuColors.BgBottom = Color(0xFF04231E); NeuColors.Surface = Color(0xFF0A2E28); NeuColors.Highlight = NeuColors.Surface; NeuColors.Shade = NeuColors.Surface }
            else { NeuColors.BgTop = Color(0xFFE8FFF5); NeuColors.BgBottom = Color(0xFFB5F5DB); NeuColors.Surface = Color(0xFFE8FFF5); NeuColors.Highlight = NeuColors.Surface; NeuColors.Shade = NeuColors.Surface; NeuColors.TextPrimary = Color(0xFF06382F); NeuColors.TextSecondary = Color(0xB306382F) }
        }
        NeuColors.Flat = true
        val glassSurface = NeuColors.Surface
        // Dialogs/sheets/menus use the surfaceContainer tiers: keep those
        // fully opaque solid glass so content behind never shows through
        // and text stays readable (update dialog was transparent).
        val glassContainer = if (minty) (if (isDark) Color(0xFF0A2E28) else Color(0xFFE8FFF5)) else if (isDark) Color(0xFF1A1E27) else Color(0xFFF2F5FA)
        val glassHigh = if (minty) (if (isDark) Color(0xFF0D3B33) else Color(0xFFD9FBEA)) else if (isDark) Color(0xFF222733) else Color(0xFFE8EEF7)
        return base.copy(
            primary = acc,
            onPrimary = if (minty) Color(0xFF04231E) else base.onPrimary,
            background = NeuColors.BgBottom,
            onBackground = NeuColors.TextPrimary,
            surface = glassSurface,
            onSurface = NeuColors.TextPrimary,
            surfaceVariant = glassSurface,
            onSurfaceVariant = NeuColors.TextSecondary,
            surfaceContainerLowest = glassContainer,
            surfaceContainerLow = glassContainer,
            surfaceContainer = glassContainer,
            scrim = Color(0x99000000),
            surfaceContainerHigh = glassHigh,
            surfaceContainerHighest = glassHigh,
            outline = if (isDark) Color(0x80FFFFFF) else Color(0x66000000),
            outlineVariant = if (isDark) Color(0x40FFFFFF) else Color(0x33000000),
        )
    }
    NeuColors.Flat = false
    return if (state.isLastWaveTheme) {
        // Update12: a manually picked accent preset/custom colour applies
        // even with Signature on (dark and light) — previously Signature
        // forced lime in dark while Settings showed e.g. Ocean selected.
        // Signature keeps its neumorphic surfaces; only the accent follows
        // the user's pick. No manual pick -> signature lime / base primary.
        val manualAccent = if (state.mode == com.lastwave.app.data.local.AccentMode.MANUAL) {
            runCatching {
                Color(android.graphics.Color.parseColor(state.accentColorHex))
            }.getOrNull()?.takeIf { state.accentColorHex.uppercase() != "#C9FB00" }
        } else {
            null
        }
        val accent = manualAccent ?: if (isDark) NeuColors.Lime else base.primary
        val legacy = if (state.useLegacyColors) base else null
        NeuColors.applyMode(isDark, accent, amoled = state.amoled, legacyScheme = legacy)
        neuColorScheme(isDark, amoled = state.amoled, liquidGlass = state.liquidGlass, legacyScheme = legacy)
    } else {
        NeuColors.applyFromScheme(base, isDark)
        base
    }
}

/** Player palette snapshot; Clear Glass provides a white-on-artwork variant. */
data class NeuPalette(
    val accent: Color,
    val onAccent: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
) {
    val accentSoft: Color get() = androidx.compose.ui.graphics.lerp(accent, surface, 0.72f)
}

val LocalNeuPalette = staticCompositionLocalOf<NeuPalette?> { null }

@Composable
fun neuPalette(): NeuPalette = LocalNeuPalette.current ?: NeuPalette(
    // Update12: accent follows the resolved scheme primary — the user's
    // selected accent preset/dynamic colour in dark AND light — instead of
    // the static NeuColors accent that stayed lime (dark Signature) or
    // artwork-brown while another accent was selected.
    accent = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    onAccent = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
    surface = NeuColors.Surface,
    textPrimary = NeuColors.TextPrimary,
    textSecondary = NeuColors.TextSecondary,
)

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
