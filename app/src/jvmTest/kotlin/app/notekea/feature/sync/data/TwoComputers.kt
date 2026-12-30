package app.notekea.feature.sync.data

import app.notekea.core.notes.data.AppRemovals
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.platform.data.JvmAppDispatchers
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.test.AfterTest
import okio.FileSystem
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.attributes.FilterCommand
import org.eclipse.jgit.attributes.FilterCommandRegistry
import org.eclipse.jgit.lib.RepositoryState

abstract class TwoComputers(name: String) {
    // The real one, as Git names it: on macOS the system's temporary folder is a link.
    protected val root: File = Files.createTempDirectory(name).toRealPath().toFile()
    protected val remote = File(root, "remote.git")
    protected val laptop = File(root, "Laptop")
    protected val desktop = File(root, "Desktop")
    protected val url: String = remote.toURI().toString()

    protected val locks = NoteLocks()
    protected val removals = AppRemovals(FileSystem.SYSTEM, JvmAppDispatchers())
    protected val git = JGitRepository(JvmAppDispatchers(), locks, removals)

    init {
        makeRemote()
    }

    protected fun makeRemote() {
        Git
            .init()
            .setBare(true)
            .setDirectory(remote)
            .setInitialBranch("main")
            .call()
            .close()

        laptop.mkdirs()
        desktop.mkdirs()
    }

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    protected fun File.write(
        path: String,
        text: String
    ) = File(this, path).apply { parentFile.mkdirs() }.writeText(text)

    protected fun File.read(path: String): String? = File(this, path).takeIf { it.isFile }?.readText()

    /** The person's own Git, and what it says. */
    protected fun File.git(vararg words: String): String =
        ProcessBuilder("git", "-c", "user.name=Ana", "-c", "user.email=ana@example.com", "-c", "core.editor=:", *words)
            .directory(this)
            .redirectErrorStream(true)
            .start()
            .run { inputStream.bufferedReader().readText().also { waitFor() } }
            .trim()

    // Git asks the filter for the text of the note once it has read the vault, just before it writes the note.
    protected fun File.onceWriting(note: String, action: () -> Unit) {
        FilterCommandRegistry.register(FILTER) { _, input, output ->
            object : FilterCommand(input, output) {
                override fun run(): Int {
                    action()
                    input.copyTo(output)
                    output.close()
                    input.close()
                    return -1
                }
            }
        }

        write(".git/info/attributes", "$note filter=meanwhile\n")

        Git.open(this).use {
            it.repository.config.setString("filter", "meanwhile", "smudge", FILTER)
            it.repository.config.save()
        }
    }

    protected fun File.state(): RepositoryState = Git.open(this).use { it.repository.repositoryState }

    /**
     * The folder as a kill at this instant would leave it, at [place]. The lock of the vault is empty and made again by
     * whoever opens it; while a sync holds it, Windows lets nobody read it, and a copy would stop there.
     */
    protected fun File.leaveAt(place: File) = walkTopDown().filter { it.name != VAULT_LOCK }.forEach {
        val copy = File(place, it.relativeTo(this).path)
        copy.parentFile.mkdirs()
        Files.copy(it.toPath(), copy.toPath(), StandardCopyOption.COPY_ATTRIBUTES)
    }

    private companion object {
        const val VAULT_LOCK = "notekea-lock"
        const val FILTER = "jgit://builtin/notekea-test/smudge"
    }
}
