package com.lastwave.app.ui.neumorphic

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.data.local.PlayerTheme
import com.lastwave.app.data.local.SeekbarStyle
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.player.BlurTransformation
import com.lastwave.app.ui.player.WaveformSlider
import com.lastwave.app.ui.player.WavyProgressTrack
import com.lastwave.app.ui.player.rememberScrubHaptics
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalLiquidGlass
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.flow.StateFlow

internal fun fmtMs(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/**
 * Nexa replacement for the expanded player. Two views: "Playing Now" (big
 * artwork + transport) and the track list (queue) with a small artwork header.
 *
 * Player chrome precedence:
 * - [PlayerTheme.CLEAR_GLASS]: iOS 27-style clear glass over a blurred
 *   album-art backdrop (implies glass materials even if the app-wide Liquid
 *   Glass toggle is off; unsupported devices get the translucent fallback in
 *   [clearGlass]).
 * - Liquid Glass toggle ON: neumorphic layout/background, but controls,
 *   pills and seekbar thumb become glass capsules.
 * - Otherwise: classic opaque neumorphic surfaces.
 *
 * [seekbarStyle] (Settings > Appearance > Experimental) is honoured in all
 * three chromes, reusing LastWave's own Wavy/Waveform implementations.
 * All playback goes through the existing [MusicPlayer].
 */
@Composable
fun NeuNowPlaying(
    state: MusicPlayerState,
    progressState: StateFlow<PlaybackProgressState>,
    player: MusicPlayer,
    isLiked: Boolean,
    onToggleLiked: () -> Unit,
    onCollapse: () -> Unit,
    lyricsState: com.lastwave.app.ui.player.LyricsUiState = com.lastwave.app.ui.player.LyricsUiState.Idle,
    onRetryLyrics: () -> Unit = {},
    seekbarStyle: SeekbarStyle = SeekbarStyle.DEFAULT,
    playerTheme: PlayerTheme = LocalPlayerTheme.current,
) {
    var showList by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    val minty = playerTheme == PlayerTheme.MINTY_MINT
    val total = playerTheme == PlayerTheme.TOTAL_GLASS || minty
    val clear = playerTheme == PlayerTheme.CLEAR_GLASS || total
    val liquid = LocalLiquidGlass.current
    val glass = clear || liquid
    val isDark = LocalIsDarkTheme.current
    // Real liquid glass (update12): same fletchmckee material as the
    // navigation rail. The background layer is the liquefiable source;
    // controls are siblings sampling it, so the backdrop bends at their
    // edges. Pre-Android 13 the material falls back to tint+border.
    val glassState = if (glass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberLiquidState()
    } else {
        null
    }
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val palette = if (clear) {
        NeuPalette(
            // Accent follows the user's selected accent (scheme primary),
            // not a hardcoded lime/brown.
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            surface = Color.White,
            textPrimary = Color.White,
            textSecondary = Color.White.copy(alpha = 0.72f),
        )
    } else {
        null
    }
    CompositionLocalProvider(
        LocalNeuPalette provides palette,
        LocalLiquidGlass provides glass,
        LocalRealGlassState provides glassState,
        // CLEAR glass in full player only (update15): 1.5dp frost max,
        // background sharp through buttons. Mini-player unchanged.
        LocalGlassFrost provides 1.5.dp,
        LocalIsDarkTheme provides if (clear) true else isDark,
    ) {
        Box(Modifier.fillMaxSize()) {
            // Glass SOURCE layer (update15): the ACTUAL visible player
            // page background, at the same coordinates controls sit over.
            // Clear Glass: the artwork ambience backdrop itself is the
            // source, now only lightly blurred (12dp) so clear-glass
            // controls show it sharp, bending at their edges — not the
            // milky frosted look of update14 (24dp frost over a 48dp
            // backdrop blur).
            // Neumorphic: a subtle non-black dark gradient (update15) so
            // Clear Glass OFF is not a pure-black screen; it is also the
            // glass source when Liquid Glass is on.
            if (minty) {
                // Minty Mint exact reference: full-screen dark teal
                // gradient, mint glow at edges, NO floating card.
                Box(Modifier.matchParentSize()) {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        listOf(Color(0xFF0A3D34), Color(0xFF04231E), Color(0xFF07382F), Color(0xFF0D6E5D)))))
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
                        listOf(Color(0xFF6DE7C1).copy(alpha = 0.28f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(0f, 0f), radius = 700f)))
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
                        listOf(Color(0xFF6DE7C1).copy(alpha = 0.22f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(1200f, 2400f), radius = 900f)))
                    Box(Modifier.fillMaxSize().border(1.dp,
                        Brush.verticalGradient(listOf(
                            Color(0xFF6DE7C1).copy(alpha = 0.5f),
                            Color(0xFF6DE7C1).copy(alpha = 0.08f),
                            Color(0xFF6DE7C1).copy(alpha = 0.45f))),
                        RoundedCornerShape(28.dp)))
                }
            } else if (clear) {
                Box(
                    Modifier
                        .matchParentSize()
                        .then(if (glassState != null) Modifier.liquefiable(glassState) else Modifier),
                ) { ClearGlassBackdrop(state.current) }
            } else {
                Box(
                    Modifier
                        .matchParentSize()
                        .then(if (glassState != null) Modifier.liquefiable(glassState) else Modifier),
                ) {
                    Box(
                        Modifier.fillMaxSize().background(
                            if (isDark) {
                                Brush.verticalGradient(
                                    listOf(Color(0xFF22252D), Color(0xFF171512), Color(0xFF100E0C)),
                                )
                            } else {
                                NeuBackground
                            },
                        ),
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                if (showLyrics) {
                    NeuLyricsView(
                        state, progressState, player, lyricsState, onRetryLyrics,
                        onBack = { showLyrics = false }, glass = glass, clear = clear,
                    )
                } else AnimatedContent(
                    targetState = showList,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "neu-view",
                ) { list ->
                    if (!list && minty) {
                        MintyMintView(
                            state, progressState, player,
                            onBack = onCollapse, onMenu = { showList = true },
                            isLiked = isLiked, onToggleLiked = onToggleLiked,
                            onLyrics = { showLyrics = true },
                        )
                    } else if (!list && total) {
                        TotalGlassView(
                            state, progressState, player,
                            onBack = onCollapse, onMenu = { showList = true },
                            isLiked = isLiked, onToggleLiked = onToggleLiked,
                            onLyrics = { showLyrics = true },
                        )
                    } else if (!list) {
                        PlayingNowView(
                            state, progressState, player,
                            onBack = onCollapse, onMenu = { showList = true },
                            isLiked = isLiked, onToggleLiked = onToggleLiked,
                            onLyrics = { showLyrics = true },
                            seekbarStyle = seekbarStyle, glass = glass, clear = clear,
                        )
                    } else {
                        TrackListView(state, player, isLiked, onToggleLiked, onBack = { showList = false }, glass = glass, clear = clear)
                    }
                }
            }
        }
    }
}

/** Blurred album-art backdrop + scrims for the Clear Glass player. */
@Composable
private fun ClearGlassBackdrop(track: PlayableTrack?) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (track != null) {
            ArtworkImage(
                name = track.title,
                artist = track.artist,
                embeddedUrl = track.artworkUrl,
                fallbackIcon = Icons.Filled.MusicNote,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.35f
                        scaleY = 1.35f
                        alpha = 0.92f
                    }
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(12.dp)
                        } else {
                            Modifier
                        },
                    ),
                decodeSizePx = 200,
                // Pre-Android 12 has no RenderEffect blur; light Coil-side
                // blur matches the 12dp backdrop.
                transformations = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    listOf(BlurTransformation(radius = 8, maxDimension = 100))
                } else {
                    emptyList()
                },
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.22f),
                        Color.Black.copy(alpha = 0.38f),
                        Color.Black.copy(alpha = 0.62f),
                    ),
                ),
            ),
        )
    }
}

@Composable
internal fun NeuIconButton(
    icon: ImageVector,
    desc: String,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    tint: Color? = null,
    glass: Boolean = false,
    clear: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = neuPalette()
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(size)
            .then(
                if (glass) Modifier.clearGlass(CircleShape, forceDark = clear)
                else Modifier.neuRaised(CircleShape, elevation = 7.dp),
            )
            .clip(CircleShape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = tint ?: palette.textSecondary, modifier = Modifier.size(size * 0.42f))
    }
}

@Composable
internal fun TopBar(title: String, onBack: () -> Unit, onMenu: (() -> Unit)?, glass: Boolean, clear: Boolean) {
    val palette = neuPalette()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        NeuIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", glass = glass, clear = clear, onClick = onBack)
        Text(
            title,
            Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary,
        )
        if (onMenu != null) NeuIconButton(Icons.Filled.Menu, "Track list", glass = glass, clear = clear, onClick = onMenu)
        else Spacer(Modifier.size(44.dp))
    }
}

@Composable
private fun PlayingNowView(
    state: MusicPlayerState,
    progressState: StateFlow<PlaybackProgressState>,
    player: MusicPlayer,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    isLiked: Boolean,
    onToggleLiked: () -> Unit,
    onLyrics: () -> Unit,
    seekbarStyle: SeekbarStyle,
    glass: Boolean,
    clear: Boolean,
) {
    val palette = neuPalette()
    val track = state.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar("PLAYING NOW", onBack, onMenu, glass, clear)
        Spacer(Modifier.weight(0.6f))
        Artwork(track, size = 220.dp, glass = glass, clear = clear)
        Spacer(Modifier.height(30.dp))
        Text(
            track?.title ?: "Nothing playing",
            fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            track?.artist.orEmpty(),
            fontSize = 13.sp, color = palette.textSecondary,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(28.dp))
        NeuSeekBar(
            progressState,
            onSeek = { player.seekTo(it) },
            style = seekbarStyle,
            isPlaying = state.isPlaying,
            glass = glass,
            clear = clear,
        )
        Spacer(Modifier.height(18.dp))
        NeuActionRow(state, player, isLiked, onToggleLiked, onBack, glass = glass, clear = clear)
        Spacer(Modifier.height(12.dp))
        NeuSecondaryRow(state, player, onLyrics, glass = glass, clear = clear)
        Spacer(Modifier.weight(0.5f))
        Transport(state, player, glass = glass, clear = clear)
        Spacer(Modifier.weight(0.7f))
    }
}

@Composable
private fun Artwork(track: PlayableTrack?, size: androidx.compose.ui.unit.Dp, glass: Boolean, clear: Boolean) {
    val palette = neuPalette()
    // Rounded-square cover in a glass/neumorphic frame in every chrome
    // (no circular vinyl-disc treatment).
    val frame = RoundedCornerShape(34.dp)
    val inner = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .size(size + 24.dp)
            .then(
                when {
                    clear -> Modifier.clearGlass(frame, forceDark = true, strong = true)
                    glass -> Modifier.clearGlass(frame, strong = true)
                    else -> Modifier.neuRaised(frame, elevation = (size.value / 14).dp)
                },
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .clip(inner)
                .border(
                    1.dp,
                    if (clear) Color.White.copy(alpha = 0.35f) else palette.textSecondary.copy(alpha = 0.25f),
                    inner,
                ),
        ) {
            if (track != null) {
                ArtworkImage(
                    name = track.title,
                    artist = track.artist,
                    embeddedUrl = track.artworkUrl,
                    fallbackIcon = Icons.Filled.MusicNote,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().background(palette.accentSoft))
            }
        }
    }
}

@Composable
internal fun Transport(state: MusicPlayerState, player: MusicPlayer, glass: Boolean, clear: Boolean, compact: Boolean = false) {
    val palette = neuPalette()
    val haptics = LocalHapticFeedback.current
    val playButton: @Composable () -> Unit = {
        Box(
            Modifier
                .size(if (compact) 76.dp else 80.dp)
                .then(
                    if (glass) Modifier.clearGlass(CircleShape, forceDark = clear, strong = true)
                    else Modifier.neuRaised(CircleShape, elevation = 9.dp, fill = palette.accent),
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            // Transparent clear glass (update16): accent
                            // is only a faint tint/edge/icon accent,
                            // background shows through the play button.
                            lerp(palette.accent, Color.White, 0.25f).copy(alpha = if (glass) 0.14f else 1f),
                            palette.accent.copy(alpha = if (glass) 0.08f else 1f),
                        ),
                    ),
                )
                .border(1.5.dp, if (glass) lerp(palette.accent, Color.White, 0.45f).copy(alpha = 0.9f) else Color.Transparent, CircleShape)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    player.togglePlayPause()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                "Play/Pause", tint = if (glass) palette.accent else palette.onAccent, modifier = Modifier.size(32.dp),
            )
        }
    }
    if (glass) {
        // No capsule container (update20, mockup approved): the three
        // glass buttons float directly on the player background, same
        // sizes/positions/spacing as inside the old capsule.
        Row(
            Modifier.padding(horizontal = if (compact) 0.dp else 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 18.dp else 30.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeuIconButton(Icons.Filled.FastRewind, "Previous", size = if (compact) 58.dp else 62.dp, glass = true, clear = clear) { player.previous() }
            playButton()
            NeuIconButton(Icons.Filled.FastForward, "Next", size = if (compact) 58.dp else 62.dp, glass = true, clear = clear) { player.next() }
        }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeuIconButton(Icons.Filled.FastRewind, "Previous", size = 62.dp) { player.previous() }
            playButton()
            NeuIconButton(Icons.Filled.FastForward, "Next", size = 62.dp) { player.next() }
        }
    }
}

/**
 * Seekbar honouring Settings > Seekbar Style in every player chrome.
 * DEFAULT keeps the thin neumorphic track (glass thumb when glass is on);
 * WAVY and WAVEFORM reuse LastWave's stock animated implementations
 * (WavyProgressTrack / WaveformSlider — the waveform is the stock
 * liquid-wave style, not per-track audio data). Tap/drag seeking, time
 * labels and scrub haptics (gated by the Haptic Feedback setting through
 * LocalHapticFeedback) behave the same in all three styles.
 */
@Composable
private fun NeuSeekBar(
    progressState: StateFlow<PlaybackProgressState>,
    onSeek: (Long) -> Unit,
    style: SeekbarStyle = SeekbarStyle.DEFAULT,
    isPlaying: Boolean = false,
    glass: Boolean = false,
    clear: Boolean = false,
) {
    val palette = neuPalette()
    val progress by progressState.collectAsStateWithLifecycle()
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableStateOf(1) }
    val dur = progress.durationMs.coerceAtLeast(1L)
    val fraction = dragFraction ?: (progress.positionMs.toFloat() / dur).coerceIn(0f, 1f)
    val scrubHaptics = rememberScrubHaptics()
    val secondary = lerp(palette.accent, Color.White, 0.35f)
    val tertiary = lerp(palette.accent, palette.textSecondary, 0.45f)

    Column(Modifier.fillMaxWidth()) {
        when (style) {
            SeekbarStyle.WAVEFORM -> WaveformSlider(
                value = fraction,
                valueRange = 0f..1f,
                onValueChange = {
                    scrubHaptics.onScrub(it)
                    dragFraction = it
                },
                onValueChangeFinished = {
                    scrubHaptics.onRelease()
                    dragFraction?.let { onSeek((it * dur).toLong()) }
                    dragFraction = null
                },
                isPlaying = isPlaying,
                primaryColor = palette.accent,
                secondaryColor = secondary,
                tertiaryColor = tertiary,
                isTranslucent = glass,
                inactiveColor = palette.textSecondary.copy(alpha = 0.35f),
                thumbColor = palette.accent,
                trackHeight = 44.dp,
                enabled = progress.durationMs > 0L,
                modifier = Modifier.fillMaxWidth(),
            )
            SeekbarStyle.WAVY, SeekbarStyle.DEFAULT -> Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (style == SeekbarStyle.WAVY) 44.dp else 28.dp)
                    .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                    .pointerInput(dur) {
                        detectTapGestures { o ->
                            val f = (o.x / widthPx).coerceIn(0f, 1f)
                            scrubHaptics.onScrub(f)
                            scrubHaptics.onRelease()
                            onSeek((f * dur).toLong())
                        }
                    }
                    .pointerInput(dur) {
                        detectDragGestures(
                            onDragStart = { o ->
                                dragFraction = (o.x / widthPx).coerceIn(0f, 1f)
                                dragFraction?.let { scrubHaptics.onScrub(it) }
                            },
                            onDrag = { c, _ ->
                                dragFraction = (c.position.x / widthPx).coerceIn(0f, 1f)
                                dragFraction?.let { scrubHaptics.onScrub(it) }
                            },
                            onDragEnd = {
                                scrubHaptics.onRelease()
                                dragFraction?.let { onSeek((it * dur).toLong()) }
                                dragFraction = null
                            },
                            onDragCancel = {
                                scrubHaptics.onRelease()
                                dragFraction = null
                            },
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                if (style == SeekbarStyle.WAVY) {
                    WavyProgressTrack(
                        fraction = { fraction },
                        isPlaying = isPlaying,
                        dragging = dragFraction != null,
                        isTranslucent = glass,
                        primaryColor = palette.accent,
                        secondaryColor = secondary,
                        tertiaryColor = tertiary,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (clear) Color.White.copy(alpha = 0.28f) else palette.textSecondary.copy(alpha = 0.32f)),
                    )
                    Box(
                        Modifier.fillMaxWidth(fraction).height(4.dp).clip(RoundedCornerShape(2.dp))
                            .background(palette.accent),
                    )
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier
                                .offset(x = (maxWidth - 16.dp) * fraction)
                                .size(16.dp)
                                .then(
                                    if (glass) Modifier.clearGlass(CircleShape, forceDark = clear, strong = true)
                                    else Modifier.neuRaised(CircleShape, elevation = 4.dp)
                                        .background(NeuColors.Surface, CircleShape),
                                )
                                .padding(4.dp)
                                .background(palette.accent, CircleShape),
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmtMs((fraction * dur).toLong()), fontSize = 10.sp, color = palette.textSecondary)
            Text(fmtMs(progress.durationMs), fontSize = 10.sp, color = palette.textSecondary)
        }
    }
}

@Composable
private fun TrackListView(
    state: MusicPlayerState,
    player: MusicPlayer,
    isLiked: Boolean,
    onToggleLiked: () -> Unit,
    onBack: () -> Unit,
    glass: Boolean,
    clear: Boolean,
) {
    val palette = neuPalette()
    Column(Modifier.fillMaxSize()) {
        TopBar(state.sourceLabel.uppercase(), onBack, onMenu = null, glass = glass, clear = clear)
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeuIconButton(
                if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Like",
                size = 40.dp, tint = if (isLiked) palette.accent else palette.textSecondary,
                glass = glass, clear = clear,
                onClick = onToggleLiked,
            )
            Artwork(state.current, size = 110.dp, glass = glass, clear = clear)
            NeuIconButton(Icons.Filled.MoreHoriz, "More", size = 40.dp, glass = glass, clear = clear) { }
        }
        Spacer(Modifier.height(20.dp))
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            itemsIndexed(state.queue) { index, t ->
                val active = index == state.currentIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            when {
                                active && glass -> Modifier.clearGlass(RoundedCornerShape(14.dp), forceDark = clear)
                                active -> Modifier.neuInset(RoundedCornerShape(14.dp))
                                else -> Modifier
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { if (active) player.togglePlayPause() else player.seekToQueueItem(index) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            t.title, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (active) palette.textPrimary else palette.textSecondary,
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                        )
                        Text(
                            t.artist, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = palette.textSecondary.copy(alpha = 0.7f),
                        )
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .then(
                                if (glass) Modifier.clearGlass(CircleShape, forceDark = clear, strong = active)
                                else Modifier.neuRaised(
                                    CircleShape, elevation = 5.dp,
                                    fill = if (active) palette.accent else NeuColors.Surface,
                                ),
                            )
                            .then(
                                if (glass && active) Modifier.background(palette.accent.copy(alpha = 0.85f), CircleShape)
                                else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (active && state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            null, modifier = Modifier.size(16.dp),
                            tint = if (active) palette.onAccent else palette.textSecondary,
                        )
                    }
                }
            }
        }
    }
}
