package com.lastwave.app.ui.neumorphic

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.ui.common.ArtworkImage
import kotlinx.coroutines.flow.StateFlow

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/**
 * Neumorphic replacement for the expanded player. Two views, like the reference:
 * "Playing Now" (big artwork + transport) and the track list (queue) with a small artwork header.
 * All playback goes through the existing [MusicPlayer], so streaming, Last.fm scrobbling,
 * lossless, lyrics fetching etc. are untouched.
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
) {
    var showList by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxSize()
            .background(NeuBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
    ) {
        if (showLyrics) NeuLyricsView(state, progressState, player, lyricsState, onRetryLyrics, onBack = { showLyrics = false }) else AnimatedContent(
            targetState = showList,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "neu-view",
        ) { list ->
            if (!list) {
                PlayingNowView(state, progressState, player, onBack = onCollapse, onMenu = { showList = true }, isLiked = isLiked, onToggleLiked = onToggleLiked, onLyrics = { showLyrics = true })
            } else {
                TrackListView(state, player, isLiked, onToggleLiked, onBack = { showList = false })
            }
        }
    }
}

@Composable
private fun NeuIconButton(
    icon: ImageVector,
    desc: String,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    tint: Color = NeuColors.TextSecondary,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .neuRaised(CircleShape, elevation = 7.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(size * 0.42f))
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit, onMenu: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        NeuIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = onBack)
        Text(
            title,
            Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Medium,
            color = NeuColors.TextSecondary,
        )
        if (onMenu != null) NeuIconButton(Icons.Filled.Menu, "Track list", onClick = onMenu)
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
) {
    val track = state.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar("PLAYING NOW", onBack, onMenu)
        Spacer(Modifier.weight(0.6f))
        Artwork(track, size = 220.dp)
        Spacer(Modifier.height(30.dp))
        Text(
            track?.title ?: "Nothing playing",
            fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
            color = NeuColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            track?.artist.orEmpty(),
            fontSize = 13.sp, color = NeuColors.TextSecondary,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(28.dp))
        NeuSeekBar(progressState, onSeek = { player.seekTo(it) })
        Spacer(Modifier.height(18.dp))
        NeuActionRow(state, player, isLiked, onToggleLiked, onBack)
        Spacer(Modifier.height(12.dp))
        NeuSecondaryRow(state, player, onLyrics)
        Spacer(Modifier.weight(0.5f))
        Transport(state, player)
        Spacer(Modifier.weight(0.7f))
    }
}

@Composable
private fun Artwork(track: PlayableTrack?, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .size(size + 28.dp)
            .neuRaised(CircleShape, elevation = (size.value / 12).dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .border(3.dp, NeuColors.Surface, CircleShape),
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
                Box(Modifier.fillMaxSize().background(NeuColors.AccentSoft))
            }
        }
    }
}

@Composable
private fun Transport(state: MusicPlayerState, player: MusicPlayer) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NeuIconButton(Icons.Filled.FastRewind, "Previous", size = 62.dp) { player.previous() }
        Box(
            Modifier
                .size(80.dp)
                .neuRaised(CircleShape, elevation = 9.dp, fill = NeuColors.Accent)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(NeuColors.Accent, androidx.compose.ui.graphics.Color.White, 0.25f), NeuColors.Accent)))
                .clickable { player.togglePlayPause() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                "Play/Pause", tint = NeuColors.OnAccent, modifier = Modifier.size(32.dp),
            )
        }
        NeuIconButton(Icons.Filled.FastForward, "Next", size = 62.dp) { player.next() }
    }
}

/** Thin track with a raised round thumb, like the reference. Commits the seek on release. */
@Composable
private fun NeuSeekBar(progressState: StateFlow<PlaybackProgressState>, onSeek: (Long) -> Unit) {
    val progress by progressState.collectAsStateWithLifecycle()
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableStateOf(1) }
    val dur = progress.durationMs.coerceAtLeast(1L)
    val fraction = dragFraction ?: (progress.positionMs.toFloat() / dur).coerceIn(0f, 1f)

    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(dur) {
                    detectTapGestures { o -> onSeek((o.x / widthPx).coerceIn(0f, 1f).times(dur).toLong()) }
                }
                .pointerInput(dur) {
                    detectDragGestures(
                        onDragStart = { o -> dragFraction = (o.x / widthPx).coerceIn(0f, 1f) },
                        onDrag = { c, _ -> dragFraction = (c.position.x / widthPx).coerceIn(0f, 1f) },
                        onDragEnd = { dragFraction?.let { onSeek((it * dur).toLong()) }; dragFraction = null },
                        onDragCancel = { dragFraction = null },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(NeuColors.AccentSoft))
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).clip(RoundedCornerShape(2.dp)).background(NeuColors.Accent))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .offset(x = (maxWidth - 16.dp) * fraction)
                        .size(16.dp)
                        .neuRaised(CircleShape, elevation = 4.dp)
                        .background(NeuColors.Surface, CircleShape)
                        .padding(4.dp)
                        .background(NeuColors.Accent, CircleShape),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmt((fraction * dur).toLong()), fontSize = 10.sp, color = NeuColors.TextSecondary)
            Text(fmt(progress.durationMs), fontSize = 10.sp, color = NeuColors.TextSecondary)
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
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(state.sourceLabel.uppercase(), onBack, onMenu = null)
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeuIconButton(
                if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Like",
                size = 40.dp, tint = if (isLiked) NeuColors.Accent else NeuColors.TextSecondary,
                onClick = onToggleLiked,
            )
            Artwork(state.current, size = 110.dp)
            NeuIconButton(Icons.Filled.MoreHoriz, "More", size = 40.dp) { }
        }
        Spacer(Modifier.height(20.dp))
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            itemsIndexed(state.queue) { index, t ->
                val active = index == state.currentIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(if (active) Modifier.neuInset(RoundedCornerShape(14.dp)) else Modifier)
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
                            color = if (active) NeuColors.TextPrimary else NeuColors.TextSecondary,
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                        )
                        Text(
                            t.artist, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = NeuColors.TextSecondary.copy(alpha = 0.7f),
                        )
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .neuRaised(CircleShape, elevation = 5.dp, fill = if (active) NeuColors.Accent else NeuColors.Surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (active && state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            null, modifier = Modifier.size(16.dp),
                            tint = if (active) NeuColors.OnAccent else NeuColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
