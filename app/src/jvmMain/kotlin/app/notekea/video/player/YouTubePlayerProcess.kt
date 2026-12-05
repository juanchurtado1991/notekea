package app.notekea.video.player

import app.notekea.core.notes.domain.YouTubeLinks
import java.lang.management.ManagementFactory

/**
 * Starts the YouTube player window ([YouTubePlayerWindow]) for a video, as Notekea started again ([RelaunchCommand])
 * with the video in its environment. One window at a time: playing another closes the one before, and closing Notekea
 * closes it.
 */
class YouTubePlayerProcess {
    private var running: Process? = null

    fun play(id: String, title: String) {
        running?.destroy()

        running = ProcessBuilder(command())
            .apply {
                environment()[YouTubePlayerWindow.ADDRESS_VARIABLE] = YouTubeLinks.playerOf(id = id)
                environment()[YouTubePlayerWindow.TITLE_VARIABLE] = title
                // What the window says goes where Notekea's own output goes, so a failed start is not silent.
                redirectErrorStream(true)
                redirectOutput(ProcessBuilder.Redirect.INHERIT)
            }
            .start()
    }

    fun close() {
        running?.destroy()
        running = null
    }

    private fun command(): List<String> = RelaunchCommand.of(
        current = ProcessHandle.current().info().command().orElseThrow(),
        javaCommand = System.getProperty("sun.java.command").orEmpty(),
        classPath = System.getProperty("java.class.path").orEmpty(),
        jvmOptions = ManagementFactory.getRuntimeMXBean().inputArguments
    )
}
