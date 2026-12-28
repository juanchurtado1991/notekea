package app.notekea.clips.data.browser

import java.nio.file.Files
import kotlin.concurrent.thread
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals

class BrowserProcessTest {
    // CI on Windows, 2026-12-28: a browser that was ended kept its files a moment more, and its profile stayed.
    @Test
    fun `a profile whose files are let go a moment later is deleted all the same`() {
        val profiles = Files.createTempDirectory("notekea-profiles")
        val folder = profiles
            .resolve("of-no-one")
            .resolve("held")
            .createDirectories()
            .toFile()
        // Windows deletes no file that is open, and the other systems none of a folder that is read alone.
        val held = folder.resolve("lockfile").apply { writeText("x") }.inputStream()
        folder.setWritable(false)

        val letGo = thread {
            Thread.sleep(HELD_MILLIS)
            held.close()
            folder.setWritable(true)
        }

        BrowserProcess.sweep(profiles)
        letGo.join()

        assertEquals(false, profiles.resolve("of-no-one").exists())
    }

    private companion object {
        const val HELD_MILLIS = 300L
    }
}
