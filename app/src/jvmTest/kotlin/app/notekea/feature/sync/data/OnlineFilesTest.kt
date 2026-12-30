package app.notekea.feature.sync.data

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import org.eclipse.jgit.api.Git

class OnlineFilesTest : TwoComputers("notekea-online") {
    @Test
    fun `a file kept online only is not read, and is as committed while it looks it`() {
        listOf("Same.md", "Newer.md", "Longer.md").forEach { laptop.write(it, "# One") }
        Git.init().setDirectory(laptop).call().use { git ->
            // Git tells apart by its text a file saved in the instant of the index.
            laptop
                .listFiles()
                .orEmpty()
                .filter { it.isFile }
                .forEach { it.setLastModified(LONG_AGO) }
            git.add().addFilepattern(".").call()
            git
                .commit()
                .setMessage("one")
                .setSign(false)
                .call()

            laptop.write("Same.md", "# Two")
            laptop.write("Longer.md", "# Three")
            listOf("Same.md", "Longer.md").forEach { File(laptop, it).setLastModified(LONG_AGO) }
            laptop.write("Newer.md", "# Two")
            File(laptop, "Newer.md").setLastModified(LONG_AGO + LATER)

            val online = VaultFiles.statusOf(git) { it.extension == "md" }.modified
            val here = VaultFiles.statusOf(git).modified

            assertEquals(
                setOf("Newer.md", "Longer.md") to setOf("Same.md", "Newer.md", "Longer.md"),
                online to here
            )
        }
    }

    @Test
    fun `the flags of a file are read where macOS keeps them`() {
        if (!System.getProperty("os.name").startsWith("Mac")) return
        laptop.write("Hidden.md", "# One")
        val file = File(laptop, "Hidden.md")
        val before = OnlineFiles.macFlagsOf(file)
        ProcessBuilder("chflags", "hidden", file.path).start().waitFor()

        assertEquals(0 to HIDDEN, before to OnlineFiles.macFlagsOf(file))
    }

    private companion object {
        const val LONG_AGO = 1_700_000_000_000L
        const val LATER = 60_000L

        // UF_HIDDEN
        const val HIDDEN = 0x8000
    }
}
