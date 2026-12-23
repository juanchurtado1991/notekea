package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.lib.Config
import org.eclipse.jgit.storage.file.FileBasedConfig
import org.eclipse.jgit.util.FS
import org.eclipse.jgit.util.SystemReader
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A person whose own Git settings ask every commit to be signed, which Notekea cannot: their vault syncs unsigned. */
class SignedCommitsTest : TwoComputers("notekea-signed") {
    private val computer = SystemReader.getInstance()

    @BeforeTest
    fun setUp() {
        val settings = File(root, "gitconfig")
        settings.writeText("[commit]\n\tgpgSign = true\n[user]\n\tsigningkey = 0A46826A\n")

        SystemReader.setInstance(
            object : SystemReader.Delegate(computer) {
                override fun openUserConfig(parent: Config?, fs: FS?) = FileBasedConfig(parent, settings, fs)
            }
        )
    }

    @AfterTest
    fun giveBack() = SystemReader.setInstance(computer)

    @Test
    fun `a first sync, a rebase and a merge all commit`() = runBlocking {
        laptop.write("Plan.md", "first\n")
        val connected = listOf(laptop, desktop).map { git.connect(it.path, url, null) }

        laptop.write("Plan.md", "laptop\n")
        desktop.write("Ideas.md", "desktop\n")
        val rebased = listOf(laptop, desktop).flatMap { synced(it) }

        laptop.write("Ideas.md", "laptop\n")
        desktop.write("Ideas.md", "desktop, again\n")
        val merged = listOf(laptop, desktop).flatMap { synced(it) }

        assertEquals(
            List(connected.size + rebased.size + merged.size) { Outcome.Success(Unit) } to
                listOf("laptop\n", "desktop, again\n", "laptop\n"),
            connected + rebased + merged to
                listOf("Plan.md", "Ideas.md", "Ideas (conflict).md").map { desktop.read(it) }
        )
    }

    private suspend fun synced(vault: File) = listOf(
        git.commitAll(vault.path, "work"),
        git.pull(vault.path, null),
        git.push(vault.path, null)
    )
}
