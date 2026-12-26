package com.lastwave.app.ui.neumorphic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.ui.player.LyricsUiState
import kotlinx.coroutines.flow.StateFlow

/** Plain raised slider (volume). value 0..1. */
@Composable
fun NeuSlider(
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    clear: Boolean = false,
) {
    val palette = neuPalette()
    var w by remember { mutableStateOf(1) }
    Box(
        modifier.height(28.dp).onSizeChanged { w = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) { detectTapGestures { o -> onChange((o.x / w).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectDragGestures { c, _ -> onChange((c.position.x / w).coerceIn(0f, 1f)) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (clear) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.28f) else palette.textSecondary.copy(alpha = 0.32f)))
        Box(Modifier.fillMaxWidth(value.coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(2.dp)).background(palette.accent))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Box(
                Modifier.offset(x = (maxWidth - 16.dp) * value.coerceIn(0f, 1f)).size(16.dp)
                    .then(
                        if (glass) Modifier.clearGlass(CircleShape, forceDark = clear, strong = true)
                        else Modifier.neuRaised(CircleShape, 4.dp).background(NeuColors.Surface, CircleShape),
                    )
                    .padding(4.dp).background(palette.accent, CircleShape),
            )
        }
    }
}

/** Lyrics button, sleep-timer button (tap cycles off/15/30/60 min) and volume slider. */
@Composable
fun NeuSecondaryRow(
    state: MusicPlayerState,
    player: MusicPlayer,
    onLyrics: () -> Unit,
    glass: Boolean = false,
    clear: Boolean = false,
) {
    val palette = neuPalette()
    val remainingMin = state.sleepTimerRemainingMs?.let { ((it + 59_999L) / 60_000L).toInt() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.height(40.dp).then(if (glass) Modifier.clearGlass(RoundedCornerShape(20.dp), forceDark = clear) else Modifier.neuRaised(RoundedCornerShape(20.dp), 6.dp)).clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onLyrics).padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lyrics, "Lyrics", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Lyrics", fontSize = 12.sp, color = palette.textSecondary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.height(40.dp).then(if (glass) Modifier.clearGlass(RoundedCornerShape(20.dp), forceDark = clear) else Modifier.neuRaised(RoundedCornerShape(20.dp), 6.dp)).clip(RoundedCornerShape(20.dp))
                .clickable { player.cycleSleepTimer() }.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, "Sleep timer",
                    tint = if (remainingMin != null) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(18.dp))
                if (remainingMin != null) {
                    Spacer(Modifier.width(4.dp))
                    Text("${remainingMin}m", fontSize = 12.sp, color = palette.accent)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Icon(Icons.Filled.VolumeUp, "Volume", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        NeuSlider(state.appVolume, { player.setAppVolume(it) }, Modifier.weight(1f), glass = glass, clear = clear)
    }
}

/** Full-screen lyrics view: synced lines highlight and follow playback, tap a line to seek. */
@Composable
fun NeuLyricsView(
    state: MusicPlayerState,
    progressState: StateFlow<PlaybackProgressState>,
    player: MusicPlayer,
    lyrics: LyricsUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    glass: Boolean = false,
    clear: Boolean = false,
) {
    val palette = neuPalette()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp)
                    .then(if (glass) Modifier.clearGlass(CircleShape, forceDark = clear) else Modifier.neuRaised(CircleShape, 7.dp))
                    .clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Close, "Close", tint = palette.textSecondary, modifier = Modifier.size(18.dp)) }
            Column(Modifier.weight(1f)) {
                Text(state.current?.title.orEmpty(), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, maxLines = 1)
                Text(state.current?.artist.orEmpty(), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    fontSize = 11.sp, color = palette.textSecondary, maxLines = 1)
            }
            Spacer(Modifier.size(44.dp))
        }
        Spacer(Modifier.height(16.dp))
        when (lyrics) {
            is LyricsUiState.Success -> {
                if (lyrics.isSynced && lyrics.lines.isNotEmpty()) {
                    val progress by progressState.collectAsStateWithLifecycle()
                    val idx = lyrics.lines.indexOfLast { it.timeMs <= progress.positionMs }.coerceAtLeast(0)
                    val list = rememberLazyListState()
                    LaunchedEffect(idx) { list.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
                    LazyColumn(Modifier.fillMaxSize(), state = list) {
                        itemsIndexed(lyrics.lines) { i, line ->
                            val cur = i == idx
                            Text(
                                line.text, Modifier.fillMaxWidth().clickable { player.seekTo(line.timeMs) }.padding(vertical = 9.dp),
                                textAlign = TextAlign.Center,
                                fontSize = if (cur) 22.sp else 17.sp,
                                fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal,
                                color = if (cur) palette.accent else palette.textSecondary,
                            )
                        }
                    }
                } else {
                    val text = lyrics.plainLyrics ?: lyrics.lines.joinToString("\n") { it.text }
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text(text, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 17.sp,
                            lineHeight = 28.sp, color = palette.textPrimary)
                    }
                }
            }
            LyricsUiState.Loading -> Msg("Loading lyrics...", null, glass, clear)
            is LyricsUiState.Error -> Msg("Couldn't load lyrics", onRetry, glass, clear)
            else -> Msg("No lyrics found", onRetry, glass, clear)
        }
    }
}

@Composable
private fun Msg(text: String, onRetry: (() -> Unit)?, glass: Boolean = false, clear: Boolean = false) {
    val palette = neuPalette()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(text, fontSize = 15.sp, color = palette.textSecondary)
        if (onRetry != null) {
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.height(40.dp).neuRaised(RoundedCornerShape(20.dp), 6.dp).clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onRetry).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Retry", fontSize = 13.sp, color = palette.accent) }
        }
    }
}
