package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.eclipse.jgit.lib.Config
import org.eclipse.jgit.storage.file.FileBasedConfig
import org.eclipse.jgit.util.FS
import org.eclipse.jgit.util.SystemReader

/** JGit gives one object to the sync and to the threads it starts itself, which load it again as they ask for it. */
class JGitSettingsTest {
    private val computer = SystemReader.getInstance()
    private val folder: File = Files.createTempDirectory("notekea-jgit-settings").toFile()
    private val settings = File(folder, "gitconfig")
    private var whileCopied: () -> Unit = {}

    @BeforeTest
    fun setUp() {
        SystemReader.setInstance(
            object : SystemReader.Delegate(computer) {
                override fun openUserConfig(parent: Config?, fs: FS) = object : FileBasedConfig(parent, settings, fs) {
                    override fun getSubsections(section: String): Set<String> {
                        whileCopied()
                        return super.getSubsections(section)
                    }
                }

                override fun openSystemConfig(parent: Config?, fs: FS?) =
                    FileBasedConfig(parent, File(folder, "system"), fs)
            }
        )

        JGitSettings.use()
    }

    @AfterTest
    fun giveBack() {
        SystemReader.setInstance(computer)
        folder.deleteRecursively()
    }

    @Test
    fun `whoever reads the settings while they are loaded again finds them as they were, never empty`() {
        settings.writeText("[user]\n\tname = Ana\n")
        val shared = SystemReader.getInstance().userConfig
        val found = mutableSetOf(nameIn(shared))

        settings.writeText("[user]\n\tname = Ana at work\n")
        whileCopied = { found += nameIn(shared) }
        SystemReader.getInstance().userConfig

        assertEquals<Any>(setOf("Ana") to "Ana at work", found to nameIn(shared))
    }

    @Test
    fun `whoever asks for the settings while they are first loaded waits for them`() {
        settings.writeText("[user]\n\tname = Ana\n")
        // Read soon after a change, JGit would load them again for whoever asks.
        settings.setLastModified(0)
        var found: String? = null
        var asking: Thread? = null

        whileCopied = {
            if (asking == null) {
                val other = thread(start = false) { found = nameIn(SystemReader.getInstance().userConfig) }
                asking = other
                other.start()
                while (other.state !in SETTLED) Thread.onSpinWait()
            }
        }

        SystemReader.getInstance().userConfig
        asking?.join()

        assertEquals("Ana", found)
    }

    @Test
    fun `the settings a sync needs keep their values, whatever characters they have`() {
        settings.writeText(
            """
            [user]
                name = "Ana # \"the \\ writer\" "
                email =
            [filter "a \"b\" ]c"]
                clean = git-lfs clean -- '%f' ; a comment
                process = "one\ttwo\nthree"
                required
            [url "https://example.com/"]
                insteadOf = one:
                insteadOf = two:
            [core]
                excludesFile = "C:\\Ana\\ignored; mine"
                editor = none
            """.trimIndent()
        )

        val own = Config().apply { fromText(settings.readText()) }
        val needed = SystemReader.getInstance().userConfig

        assertEquals(
            valuesOf(own) + listOf(listOf("one:", "two:"), null),
            valuesOf(needed) + listOf(
                needed.getStringList("url", "https://example.com/", "insteadOf").toList(),
                needed.getString("core", null, "editor")
            )
        )
    }

    private fun nameIn(config: Config): String? = config.getString("user", null, "name")

    private fun valuesOf(config: Config): List<Any?> = listOf(
        nameIn(config),
        config.getString("user", null, "email").orEmpty(),
        config.getString("filter", FILTER, "clean"),
        config.getString("filter", FILTER, "process"),
        config.getBoolean("filter", FILTER, "required", false),
        config.getString("core", null, "excludesFile")
    )

    private companion object {
        const val FILTER = "a \"b\" ]c"
        val SETTLED = setOf(Thread.State.BLOCKED, Thread.State.TERMINATED)
    }
}
