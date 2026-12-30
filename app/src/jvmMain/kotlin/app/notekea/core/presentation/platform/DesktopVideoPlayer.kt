package app.notekea.core.presentation.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaVideoControls
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaVideoFrame
import app.notekea.core.presentation.designsystem.components.attachments.VideoControlActions
import app.notekea.core.presentation.designsystem.components.attachments.VideoFrameLabels
import app.notekea.resources.Res
import app.notekea.resources.video_fullscreen
import app.notekea.resources.video_fullscreen_exit
import app.notekea.resources.video_mute
import app.notekea.resources.video_pause
import app.notekea.resources.video_play
import app.notekea.resources.video_position
import app.notekea.resources.video_unmute
import app.notekea.resources.video_volume
import io.github.kdroidfilter.composemediaplayer.VideoPlayerState
import io.github.kdroidfilter.composemediaplayer.VideoPlayerSurface
import io.github.kdroidfilter.composemediaplayer.rememberVideoPlayerState
import org.jetbrains.compose.resources.stringResource
import java.io.File

private const val SLIDER_END = 1000f
private const val FULL_VOLUME = 1f

@Composable
fun DesktopVideoPlayer(location: String, onCannotPlay: () -> Unit, modifier: Modifier = Modifier) {
    // Must run before the player state starts GStreamer, whose signal trap would quit Notekea.
    remember { GStreamerSignals.leaveToJvm() }
    val player = rememberVideoPlayerState()
    val error = player.error

    LaunchedEffect(location) { player.openUri(File(location).absolutePath) }

    LaunchedEffect(error) {
        if (error != null) onCannotPlay()
    }

    NotekeaVideoFrame({ Controls(player) }, modifier) {
        // Surface only once the video is open: on Linux the player keeps the first ratio it sees, stretching vertical
        // videos.
        if (player.hasMedia) {
            VideoPlayerSurface(
                player,
                Modifier.fillMaxSize(),
                overlay = { FullscreenControls(player) }
            )
        }
    }
}

@Composable
private fun FullscreenControls(player: VideoPlayerState) {
    if (!player.isFullscreen) return

    Box(Modifier.fillMaxSize(), Alignment.BottomCenter) { Controls(player) }
}

@Composable
private fun Controls(player: VideoPlayerState) {
    var heard by remember(player) { mutableFloatStateOf(FULL_VOLUME) }

    NotekeaVideoControls(
        player.isPlaying,
        player.isFullscreen,
        {
            player.sliderPos / SLIDER_END
        },
        { "${player.positionText} / ${player.durationText}" },
        { player.volume },
        labels(),
        VideoControlActions(
            {
                if (player.isPlaying) player.pause() else player.play()
            },
            { player.seekTo(it * SLIDER_END) },
            { player.volume = it },
            {
                if (player.volume > 0f) {
                    heard = player.volume
                    player.volume = 0f
                } else {
                    player.volume = heard
                }
            },
            { player.toggleFullscreen() }
        )
    )
}

@Composable
private fun labels(): VideoFrameLabels = VideoFrameLabels(
    stringResource(Res.string.video_play),
    stringResource(Res.string.video_pause),
    stringResource(Res.string.video_position),
    stringResource(Res.string.video_mute),
    stringResource(Res.string.video_unmute),
    stringResource(Res.string.video_volume),
    stringResource(Res.string.video_fullscreen),
    stringResource(Res.string.video_fullscreen_exit)
)
