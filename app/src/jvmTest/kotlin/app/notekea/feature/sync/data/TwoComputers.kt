package app.notekea.feature.sync.data

import app.notekea.core.notes.data.AppRemovals
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.platform.data.JvmAppDispatchers
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import okio.FileSystem
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.RepositoryState

abstract class TwoComputers(name: String) {
    protected val root: File = Files.createTempDirectory(name).toFile()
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

    protected fun File.state(): RepositoryState = Git.open(this).use { it.repository.repositoryState }
}
