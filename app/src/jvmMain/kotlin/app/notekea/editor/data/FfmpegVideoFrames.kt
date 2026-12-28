package app.notekea.editor.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.platform.data.readCommand
import kotlinx.coroutines.withContext

/**
 * A video's frames as pictures, with the FFmpeg Notekea downloads once ([FfmpegInstaller], the one that makes videos
 * smaller): the frame at a second as a PNG at most [WIDTH] wide, null past the video's end or when FFmpeg is not
 * there.
 */
internal class FfmpegVideoFrames(
    private val installer: FfmpegInstaller,
    private val dispatchers: AppDispatchers
) {
    suspend fun frameAt(
        file: String,
        seconds: Int
    ): ByteArray? = withContext(dispatchers.io) {
        val program = installer.program({}).valueOrNull() ?: return@withContext null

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

        // Null when FFmpeg failed or hung: half a picture would be kept for good as the video's poster.
        readCommand(arguments)?.takeIf { it.isNotEmpty() }
    }

    private companion object {
        const val WIDTH = 480
    }
}
