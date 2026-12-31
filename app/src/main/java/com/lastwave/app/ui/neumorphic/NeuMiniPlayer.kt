package com.lastwave.app.ui.neumorphic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.playback.PlaybackChromeState
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.data.local.PlayerTheme
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.flow.StateFlow

/**
 * Mini-player pill shown above the bottom navigation. Neumorphic by default;
 * glass when Liquid Glass is on, and dark clear-glass when the Clear Glass
 * player theme is selected (real backdrop refraction when Liquid Glass is
 * also on; translucent fallback pill otherwise).
 */
@Composable
fun NeuMiniPlayer(
    state: PlaybackChromeState,
    progressState: StateFlow<PlaybackProgressState>,
    onExpand: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val progress by progressState.collectAsStateWithLifecycle()
    val frac = if (progress.durationMs > 0) (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f) else 0f
    val pill = RoundedCornerShape(28.dp)
    val clear = LocalPlayerTheme.current == PlayerTheme.CLEAR_GLASS || LocalPlayerTheme.current == PlayerTheme.TOTAL_GLASS || LocalPlayerTheme.current == PlayerTheme.MINTY_MINT
    val glass = clear || LocalLiquidGlass.current
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val palette = if (clear) {
        NeuPalette(
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            surface = Color.White,
            textPrimary = Color.White,
            textSecondary = Color.White.copy(alpha = 0.72f),
        )
    } else {
        neuPalette()
    }

    Box(modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = bottomPadding)) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(
                    if (glass) Modifier.clearGlass(pill, forceDark = clear, strong = true)
                    else Modifier.neuRaised(pill, elevation = 8.dp),
                )
                // Tinted glass body so title/artist stay readable over
                // scrolling content behind the pill.
                .then(
                    if (glass) Modifier.background(
                        // Stronger tint over real glass: title/artist stay
                        // readable over scrolling content, light and dark.
                        if (clear) Color.Black.copy(alpha = 0.42f)
                        else if (com.lastwave.app.ui.theme.LocalIsDarkTheme.current) {
                            Color.Black.copy(alpha = 0.38f)
                        } else {
                            Color.White.copy(alpha = 0.52f)
                        },
                        pill,
                    ) else Modifier,
                )
                .clip(pill)
                .clickable(onClick = onExpand),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).then(if (glass) Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp)) else Modifier)) {
                    ArtworkImage(
                        name = track.title, artist = track.artist, embeddedUrl = track.artworkUrl,
                        fallbackIcon = Icons.Filled.MusicNote, modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, fontSize = 11.sp, color = palette.textSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    Modifier.size(42.dp)
                        .then(
                            if (glass) Modifier.clearGlass(CircleShape, forceDark = clear, strong = true)
                            else Modifier.neuRaised(CircleShape, 6.dp, palette.accent),
                        )
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = if (glass) 0.14f else 1f))
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, null,
                        tint = if (glass) palette.accent else palette.onAccent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(38.dp)
                        .then(
                            if (glass) Modifier.clearGlass(CircleShape, forceDark = clear)
                            else Modifier.neuRaised(CircleShape, 5.dp),
                        )
                        .clip(CircleShape).clickable(onClick = onNext),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.SkipNext, null, tint = palette.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
            Box(Modifier.fillMaxWidth().height(3.dp).background(if (clear) Color.White.copy(alpha = 0.28f) else palette.textSecondary.copy(alpha = 0.32f))) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(palette.accent))
            }
        }
    }
}
