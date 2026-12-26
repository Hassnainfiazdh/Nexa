package com.lastwave.app.ui.neumorphic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.ui.common.DownloadMenuViewModel
import com.lastwave.app.ui.common.TrackDownloadStatus
import com.lastwave.app.ui.common.TrackLinkViewModel
import android.content.Intent
import androidx.compose.ui.platform.LocalContext

@Composable
private fun ActionBtn(
    icon: ImageVector,
    desc: String,
    on: Boolean,
    glass: Boolean = false,
    clear: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = neuPalette()
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier.size(46.dp)
            .then(
                if (glass) Modifier.clearGlass(CircleShape, forceDark = clear, strong = on)
                else Modifier.neuRaised(CircleShape, 7.dp),
            )
            .clip(CircleShape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = if (on) palette.accent else palette.textSecondary, modifier = Modifier.size(21.dp))
    }
}

/** Like, shuffle, repeat and download, wired to the same player/download code as the original UI. */
@Composable
fun NeuActionRow(
    state: MusicPlayerState,
    player: MusicPlayer,
    isLiked: Boolean,
    onToggleLiked: () -> Unit,
    onCollapse: () -> Unit,
    glass: Boolean = false,
    clear: Boolean = false,
) {
    val track = state.current ?: return
    val dl: DownloadMenuViewModel = hiltViewModel()
    val link: TrackLinkViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val active by dl.activeDownloads.collectAsStateWithLifecycle()
    var status by remember { mutableStateOf(TrackDownloadStatus.NOT_DOWNLOADED) }
    LaunchedEffect(track.title, track.artist, active.size) { status = dl.checkStatus(track.title, track.artist) }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        ActionBtn(Icons.Filled.Shuffle, "Shuffle", state.shuffleEnabled, glass, clear) { player.toggleShuffle() }
        ActionBtn(if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Favorite", isLiked, glass, clear, onToggleLiked)
        ActionBtn(
            if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            "Repeat", state.repeatMode != Player.REPEAT_MODE_OFF, glass, clear,
        ) { player.cycleRepeatMode() }
        ActionBtn(
            if (status == TrackDownloadStatus.DOWNLOADED) Icons.Filled.CheckCircle else Icons.Filled.Download,
            "Download", status != TrackDownloadStatus.NOT_DOWNLOADED, glass, clear,
        ) {
            if (status == TrackDownloadStatus.NOT_DOWNLOADED) {
                onCollapse()
                dl.download(track.title, track.artist, track.album, track.artworkUrl, track.videoId, track.durationMs)
            }
        }
        ActionBtn(Icons.Filled.Share, "Share", false, glass, clear) {
            val id = track.videoId?.takeIf { it.isNotBlank() }
            if (id != null) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, track.title)
                    putExtra(Intent.EXTRA_TEXT, "${track.title} - ${track.artist}\nhttps://music.youtube.com/watch?v=$id")
                }
                ctx.startActivity(Intent.createChooser(send, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                link.copyYouTubeLink(track.title, track.artist, null, null)
            }
        }
    }
}
