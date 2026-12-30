package app.notekea.feature.editor.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.platform.data.readCommand
import kotlinx.coroutines.withContext

internal class FfmpegVideoFrames(private val installer: FfmpegInstaller, private val dispatchers: AppDispatchers) {
    suspend fun frameAt(file: String, seconds: Int): ByteArray? = withContext(dispatchers.io) {
        // A note being shown never downloads anything: with no FFmpeg yet, the video has no picture.
        val program = installer.installed() ?: return@withContext null

        val arguments = listOf(
            program,
            "-hide_banner",
            "-loglevel",
            "error",
            "-ss",
            seconds.toString(),
            "-i",
            file,
            "-frames:v",
            "1",
            "-vf",
            "scale=$WIDTH:-2",
            "-f",
            "image2pipe",
            "-vcodec",
            "png",
            "-"
        )

        // Null when FFmpeg failed or hung: half a picture would be kept for good as the poster.
        readCommand(arguments)?.takeIf { it.isNotEmpty() }
    }

    private companion object {
        const val WIDTH = 480
    }
}
