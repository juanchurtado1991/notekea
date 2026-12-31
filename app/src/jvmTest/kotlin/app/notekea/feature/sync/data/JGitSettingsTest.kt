package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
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
    private val measured = File(folder, "jgit")
    private var whileCopied: (section: String) -> Unit = {}

    @BeforeTest
    fun setUp() {
        SystemReader.setInstance(
            object : SystemReader.Delegate(computer) {
                override fun openUserConfig(parent: Config?, fs: FS) = object : FileBasedConfig(parent, settings, fs) {
                    override fun getSubsections(section: String): Set<String> {
                        whileCopied(section)
                        return super.getSubsections(section)
                    }
                }

                override fun openJGitConfig(parent: Config?, fs: FS) = FileBasedConfig(parent, measured, fs)

                // As JGit gives it with no Git installed.
                override fun openSystemConfig(parent: Config?, fs: FS) = object : FileBasedConfig(parent, null, fs) {
                    override fun load() = Unit

                    override fun isOutdated() = false
                }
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
    fun `whoever reads the settings while they are loaded again finds them whole, never empty`() {
        settings.writeText("[user]\n\tname = Ana\n")
        val shared = SystemReader.getInstance().userConfig
        val found = mutableSetOf(nameIn(shared))

        settings.writeText("[user]\n\tname = Ana at work\n")
        whileCopied = { found += nameIn(shared) }
        SystemReader.getInstance().userConfig

        assertEquals<Any>(setOf("Ana", "Ana at work") to "Ana at work", found to nameIn(shared))
    }

    // Whoever asks may hold a lock of JGit's that the loading needs, so waiting for it could be for good.
    @Test
    fun `whoever asks for the settings while they are first loaded has them whole, and waits for nobody`() {
        settings.writeText("[user]\n\tname = Ana\n")
        // Read soon after a change, JGit would load them again for whoever asks.
        settings.setLastModified(0)
        val found = mutableListOf<Pair<Boolean, String?>>()
        whileCopied = onceIn("user") { found += askedMeanwhile() }

        SystemReader.getInstance().userConfig

        assertEquals(listOf<Pair<Boolean, String?>>(true to "Ana"), found)
    }

    @Test
    fun `settings changed while they are copied are the ones that stay`() {
        settings.writeText("[user]\n\tname = Ana\n")
        val shared = SystemReader.getInstance().userConfig
        settings.writeText("[user]\n\tname = Ana at work\n")

        whileCopied = onceIn("filter") {
            settings.writeText("[user]\n\tname = Ana at home\n")
            settings.setLastModified(0)
            askedMeanwhile()
        }

        SystemReader.getInstance().userConfig

        assertEquals("Ana at home", nameIn(shared))
    }

    @Test
    fun `what JGit measured of the disk is known with no Git installed`() {
        measured.writeText("[filesystem \"disk\"]\n\ttimestampResolution = 7 nanoseconds\n")
        measured.setLastModified(0)

        val known = SystemReader.getInstance().userConfig

        assertEquals("7 nanoseconds", known.getString("filesystem", "disk", "timestampResolution"))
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

    private fun onceIn(section: String, action: () -> Unit): (String) -> Unit {
        val isLeft = AtomicBoolean(true)
        return { if (it == section && isLeft.compareAndSet(true, false)) action() }
    }

    /** Whether another thread that asks now has its answer, and the name it found. */
    private fun askedMeanwhile(): Pair<Boolean, String?> {
        val found = AtomicReference<String>()
        val other = thread(isDaemon = true) { found.set(nameIn(SystemReader.getInstance().userConfig)) }
        other.join(FOR_GOOD_MILLIS)
        return !other.isAlive to found.get()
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
        const val FOR_GOOD_MILLIS = 10_000L
    }
}
