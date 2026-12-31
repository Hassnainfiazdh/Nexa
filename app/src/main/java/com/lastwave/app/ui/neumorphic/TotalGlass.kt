package com.lastwave.app.ui.neumorphic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.player.rememberScrubHaptics
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * TOTAL GLASS player theme (separate selectable theme; default player
 * untouched): one floating clear-glass card over the blurred artwork
 * backdrop, large album at the top of the card, title/artist, waveform
 * seekbar, action icons and clear-glass transport inside the card.
 * Same clear material as the approved player: white specular edge,
 * transparent body, no colorful borders, not frosted/plastic.
 */
@Composable
fun TotalGlassView(
    state: MusicPlayerState,
    progressState: StateFlow<PlaybackProgressState>,
    player: MusicPlayer,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    isLiked: Boolean,
    onToggleLiked: () -> Unit,
    onLyrics: () -> Unit,
    minty: Boolean = false,
) {
    val palette = neuPalette()
    val track = state.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar("PLAYING NOW", onBack, onMenu, glass = true, clear = true)
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clearGlass(RoundedCornerShape(36.dp), forceDark = true, strong = true)
                .then(if (minty) Modifier.border(1.5.dp, Color(0xFF6DE7C1).copy(alpha = 0.65f), RoundedCornerShape(36.dp)) else Modifier)
                .padding(16.dp),
        ) {
            Column(Modifier.fillMaxSize()) {
                val artShape = RoundedCornerShape(24.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(artShape)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), artShape),
                ) {
                    if (track != null) {
                        ArtworkImage(
                            name = track.title,
                            artist = track.artist,
                            embeddedUrl = track.artworkUrl,
                            fallbackIcon = Icons.Filled.MusicNote,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            track?.title ?: "Nothing playing",
                            fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            track?.artist.orEmpty(),
                            fontSize = 13.sp, color = palette.textSecondary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    NeuIconButton(
                        Icons.Filled.Lyrics, "Lyrics", size = 40.dp,
                        glass = true, clear = true, onClick = onLyrics,
                    )
                }
                Spacer(Modifier.height(10.dp))
                TotalGlassWaveform(
                    progressState = progressState,
                    seedKey = (track?.title.orEmpty() + "|" + track?.artist.orEmpty()),
                    accent = if (minty) Color(0xFF6DE7C1) else palette.accent, minty = minty,
                    onSeek = { player.seekTo(it) },
                )
                Spacer(Modifier.height(8.dp))
                NeuActionRow(state, player, isLiked, onToggleLiked, onBack, glass = true, clear = true)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Transport(state, player, glass = true, clear = true, compact = true)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * Waveform seekbar: deterministic pseudo-waveform per track (streaming
 * has no local file for real peaks), played portion in accent, tap/drag
 * to seek with scrub haptics.
 */
@Composable
private fun TotalGlassWaveform(
    progressState: StateFlow<PlaybackProgressState>,
    seedKey: String,
    accent: Color,
    minty: Boolean = false,
    onSeek: (Long) -> Unit,
) {
    val palette = neuPalette()
    val progress by progressState.collectAsStateWithLifecycle()
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableStateOf(1) }
    val dur = progress.durationMs.coerceAtLeast(1L)
    val fraction = dragFraction ?: (progress.positionMs.toFloat() / dur).coerceIn(0f, 1f)
    val scrubHaptics = rememberScrubHaptics()
    val bars = remember(seedKey) {
        val rnd = Random(seedKey.hashCode())
        val raw = FloatArray(56) { 0.25f + rnd.nextFloat() * 0.75f }
        // Smooth so it reads like a waveform, not noise; add a gentle arc.
        List(56) { i ->
            val a = raw[maxOf(0, i - 1)]; val b = raw[i]; val c = raw[minOf(55, i + 1)]
            val arc = 0.75f + 0.25f * abs(sin(i / 55f * Math.PI)).toFloat()
            ((a + b * 2f + c) / 4f * arc).coerceIn(0.12f, 1f)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmtMs((fraction * dur).toLong()), fontSize = 10.sp, color = palette.textSecondary)
            Text(fmtMs(progress.durationMs), fontSize = 10.sp, color = palette.textSecondary)
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(dur) {
                    detectTapGestures { o ->
                        val f = (o.x / widthPx).coerceIn(0f, 1f)
                        scrubHaptics.onScrub(f); scrubHaptics.onRelease()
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
                        onDragCancel = { scrubHaptics.onRelease(); dragFraction = null },
                    )
                },
        ) {
            val n = bars.size
            val slot = size.width / n
            val barW = slot * 0.55f
            bars.forEachIndexed { i, h ->
                val played = (i + 0.5f) / n <= fraction
                val bh = size.height * h
                drawRoundRect(
                    color = if (played) accent else if (minty) Color(0xFF6DE7C1).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(i * slot + (slot - barW) / 2f, (size.height - bh) / 2f),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }
        }
    }
}
