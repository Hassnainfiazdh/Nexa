package com.lastwave.app.ui.neumorphic

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.player.rememberScrubHaptics
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

val Mint = Color(0xFF6DE7C1)
val MintDeep = Color(0xFF04231E)

/** Minty Mint: exact reference layout — full-screen teal gradient, no card. */
@Composable
fun MintyMintView(
    state: MusicPlayerState,
    progressState: StateFlow<PlaybackProgressState>,
    player: MusicPlayer,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    isLiked: Boolean,
    onToggleLiked: () -> Unit,
    onLyrics: () -> Unit,
) {
    val track = state.current
    val ctx = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
    // Fit full reference layout on one screen: album scales with height.
    val albumSize = minOf(maxWidth, maxHeight * 0.34f)
    val compact = maxHeight < 760.dp
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MintIcon(Icons.Filled.KeyboardArrowDown, "Collapse", 30.dp, onClick = onBack)
            Text("NOW PLAYING", Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 12.sp, letterSpacing = 2.sp, color = Mint.copy(alpha = 0.85f))
            MintIcon(Icons.Filled.MoreVert, "Queue", 26.dp, onClick = onMenu)
        }
        Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
        val artShape = RoundedCornerShape(28.dp)
        Box(Modifier.size(albumSize).align(Alignment.CenterHorizontally).clip(artShape)
            .border(1.dp, Mint.copy(alpha = 0.45f), artShape)) {
            if (track != null) ArtworkImage(track.title, track.artist, track.artworkUrl,
                Icons.Filled.MusicNote, Modifier.fillMaxSize())
            else Box(Modifier.fillMaxSize().background(MintDeep))
        }
        Spacer(Modifier.height(if (compact) 12.dp else 18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(track?.title ?: "Nothing playing", fontSize = 24.sp, lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(track?.artist.orEmpty(), fontSize = 15.sp, color = Color(0xFFB9D8CE),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(48.dp).clip(CircleShape).clickable { onToggleLiked() },
                contentAlignment = Alignment.Center) {
                Icon(if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    "Like", tint = Mint, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        MintWaveform(progressState, track?.title.orEmpty() + "|" + track?.artist.orEmpty()) { player.seekTo(it) }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            MintToggle(Icons.Filled.Shuffle, "Shuffle", state.shuffleEnabled) { player.toggleShuffle() }
            MintIcon(Icons.Filled.SkipPrevious, "Previous", 36.dp) { player.previous() }
            val haptics = LocalHapticFeedback.current
            Box(Modifier.size(if (compact) 64.dp else 72.dp)
                .shadow(24.dp, CircleShape, ambientColor = Mint, spotColor = Mint)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFB5F5DB), Mint, Color(0xFF2EC7A4))))
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    player.togglePlayPause()
                }, contentAlignment = Alignment.Center) {
                Icon(if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    "Play/Pause", tint = MintDeep, modifier = Modifier.size(38.dp))
            }
            MintIcon(Icons.Filled.SkipNext, "Next", 36.dp) { player.next() }
            MintToggle(
                if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                "Repeat", state.repeatMode != Player.REPEAT_MODE_OFF) { player.cycleRepeatMode() }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onLyrics() }.padding(6.dp)) {
                Icon(Icons.Filled.FormatQuote, "Lyrics", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                Text("Lyrics", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
            }
            MintIcon(Icons.Filled.Bedtime, "Sleep timer", 24.dp,
                tint = if (state.sleepTimerRemainingMs != null) Mint else Color.White.copy(alpha = 0.8f)) {
                player.cycleSleepTimer()
            }
            MintIcon(Icons.AutoMirrored.Filled.QueueMusic, "Queue", 24.dp,
                tint = Color.White.copy(alpha = 0.8f), onClick = onMenu)
            MintIcon(Icons.Filled.IosShare, "Share", 24.dp, tint = Color.White.copy(alpha = 0.85f)) {
                val id = track?.videoId?.takeIf { it.isNotBlank() }
                if (track != null) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, track.title)
                        putExtra(Intent.EXTRA_TEXT, if (id != null)
                            "${track.title} - ${track.artist}\nhttps://music.youtube.com/watch?v=$id"
                            else "${track.title} - ${track.artist}")
                    }
                    ctx.startActivity(Intent.createChooser(send, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val quality = when {
            state.isLossless && state.bitrateKbps != null -> "Lossless • ${state.bitrateKbps} kbps"
            state.isLossless -> "Lossless"
            state.bitrateKbps != null -> "${state.audioCodec ?: "Audio"} • ${state.bitrateKbps} kbps"
            else -> "Lossless • 320 kbps"
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Mint.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Smartphone, null, tint = Mint, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (state.isCasting) "Casting" else "Phone Speaker", fontSize = 15.sp,
                    fontWeight = FontWeight.Medium, color = Color.White)
                Text(quality, fontSize = 12.sp, color = Color(0xFFB9D8CE))
            }
            Icon(Icons.Filled.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
    }
    }
}

@Composable
private fun MintIcon(icon: ImageVector, desc: String, size: androidx.compose.ui.unit.Dp,
    tint: Color = Color.White, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(Modifier.size(48.dp).clip(CircleShape).clickable {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onClick()
    }, contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun MintToggle(icon: ImageVector, desc: String, on: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MintIcon(icon, desc, 26.dp, tint = Color.White, onClick = onClick)
        Box(Modifier.size(5.dp).clip(CircleShape)
            .background(if (on) Mint else Color.Transparent))
    }
}

@Composable
private fun MintWaveform(progressState: StateFlow<PlaybackProgressState>, seedKey: String, onSeek: (Long) -> Unit) {
    val progress by progressState.collectAsStateWithLifecycle()
    var drag by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableStateOf(1) }
    val dur = progress.durationMs.coerceAtLeast(1L)
    val fraction = drag ?: (progress.positionMs.toFloat() / dur).coerceIn(0f, 1f)
    val scrub = rememberScrubHaptics()
    val bars = remember(seedKey) {
        val rnd = Random(seedKey.hashCode())
        val raw = FloatArray(56) { 0.25f + rnd.nextFloat() * 0.75f }
        List(56) { i ->
            val a = raw[maxOf(0, i - 1)]; val b = raw[i]; val c = raw[minOf(55, i + 1)]
            val arc = 0.75f + 0.25f * abs(sin(i / 55f * Math.PI)).toFloat()
            ((a + b * 2f + c) / 4f * arc).coerceIn(0.12f, 1f)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(46.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(dur) { detectTapGestures { o ->
                val f = (o.x / widthPx).coerceIn(0f, 1f)
                scrub.onScrub(f); scrub.onRelease(); onSeek((f * dur).toLong()) } }
            .pointerInput(dur) { detectDragGestures(
                onDragStart = { o -> drag = (o.x / widthPx).coerceIn(0f, 1f); drag?.let { scrub.onScrub(it) } },
                onDrag = { c, _ -> drag = (c.position.x / widthPx).coerceIn(0f, 1f); drag?.let { scrub.onScrub(it) } },
                onDragEnd = { scrub.onRelease(); drag?.let { onSeek((it * dur).toLong()) }; drag = null },
                onDragCancel = { scrub.onRelease(); drag = null }) }
        ) {
            val n = bars.size; val slot = size.width / n; val barW = slot * 0.55f
            bars.forEachIndexed { i, h ->
                val played = (i + 0.5f) / n <= fraction
                val bh = size.height * h
                val x = i * slot + (slot - barW) / 2f; val y = (size.height - bh) / 2f
                if (played) drawRoundRect(Mint.copy(alpha = 0.35f),
                    Offset(x - barW * 0.7f, y - 3f), Size(barW * 2.4f, bh + 6f),
                    CornerRadius(barW, barW))
                drawRoundRect(if (played) Mint else Mint.copy(alpha = 0.32f),
                    Offset(x, y), Size(barW, bh), CornerRadius(barW / 2f, barW / 2f))
            }
            drawCircle(Color(0xFFB5F5DB), radius = 7f,
                center = Offset(size.width * fraction, size.height / 2f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmtMs((fraction * dur).toLong()), fontSize = 12.sp, color = Color(0xFFB9D8CE))
            Text("-" + fmtMs((dur - fraction * dur).toLong().coerceAtLeast(0)), fontSize = 12.sp,
                color = Color(0xFFB9D8CE))
        }
    }
}
