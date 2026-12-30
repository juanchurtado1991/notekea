package app.notekea.autotest.cases.m4

import app.notekea.autotest.cases.m1.PLAYGROUND
import com.testbuddy.SuiteBuilder
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.time.Duration.Companion.minutes

private const val FILM = "Film.mp4"

// Over the 100 MB Git hosts take; a sparse file, so it takes no room on the disk.
private const val FILM_BYTES = 101L * 1024 * 1024

internal fun SuiteBuilder.largeFileCases() {
    automated(
        "4.2-08",
        "A file over 100 MB is left out of the repository, stays in the vault, and a dialog names it",
        2.minutes
    ) {
        val remote = bareRemote()
        connect(remote)
        clickIcon("Close")

        RandomAccessFile(file("$PLAYGROUND/$FILM").toFile(), "rw").use {
            it.setLength(FILM_BYTES)
        }

        // The commit comes ten seconds after this edit, so the note reaching the repository shows it was made.
        Files.writeString(file("$PLAYGROUND/Next.md"), "# Next\n\nWritten beside the film.\n")

        expectInRemote(remote, "Next.md") { it != null }

        expectText("Files too large to sync")
        expectText(FILM)

        expectInRemote(remote, FILM) { it == null }

        click("OK")
        expectNoText("Files too large to sync")
        expectFile("$PLAYGROUND/$FILM")
    }
}
