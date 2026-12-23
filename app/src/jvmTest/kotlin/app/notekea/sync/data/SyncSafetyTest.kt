package app.notekea.sync.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.SyncError
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.errors.TransportException
import java.io.File
import java.nio.file.Files
import kotlin.io.path.createFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * A second conflict of a note must not overwrite the copy the first one kept, "keep both" must work when "Note
 * (mine).md" is there, and an address written with its token must not show it in an error.
 */
class SyncSafetyTest {
    @Test
    fun `a name already taken gives the next free one beside it, a free one itself`() {
        val folder = Files.createTempDirectory("notekea-free")
        val mine = folder.resolve("Plan (mine).md")
        val free = FreeFile.beside(mine.toFile()).name
        mine.createFile()
        val second = FreeFile.beside(mine.toFile()).name
        folder.resolve(second).createFile()

        assertEquals(
            listOf("Plan (mine).md", "Plan (mine) 2.md", "Plan (mine) 3.md"),
            listOf(free, second, FreeFile.beside(mine.toFile()).name)
        )
    }

    @Test
    fun `an error never shows the token an address was written with`() {
        val error = JGitErrors.of(
            IllegalStateException("https://ghp_secret123@github.com/me/notes.git: not found")
        )

        assertEquals(
            SyncError.Failed("https://github.com/me/notes.git: not found"),
            error
        )
    }

    // Bug hunt, 2026-11-17: a conflict copy whose move failed stayed where it was, and the next was written over it.
    @Test
    fun `a move aside that cannot happen throws and leaves the file where it was`() {
        val folder = Files.createTempDirectory("notekea-move").toFile()
        val copy = File(folder, "Plan (conflict).md").apply { writeText("The first conflict.") }
        val unreachable = File(folder, "Gone/Plan (mine).md")

        val isThrown = runCatching {
            FreeFile.moveBeside(copy, unreachable)
        }.isFailure

        assertEquals(
            true to "The first conflict.",
            isThrown to copy.readText()
        )
    }

    // Bug hunt, 2026-11-17: a "401" in the address made any error a refused token, and the token was deleted.
    @Test
    fun `a transport error is a refused token by what Git says, never by the numbers in the address`() {
        val errors = listOf(
            "https://example.com/team401/notes403.git: connection reset",
            "https://example.com/me/notes.git: not authorized",
            "https://example.com/me/notes.git: git-receive-pack not permitted on 'https://example.com/me/notes.git/'"
        ).map { JGitErrors.of(TransportException(it)) }

        assertEquals(
            listOf(
                SyncError.Failed("https://example.com/team401/notes403.git: connection reset"),
                SyncError.AuthFailed,
                SyncError.AuthFailed
            ),
            errors
        )
    }

    // A file over the host's limit, once committed, had every push refused for good.
    @Test
    fun `a new file over the limit is left out of the repository, and the rest is still seen`() {
        val folder = Files.createTempDirectory("notekea-large").toFile()

        val untracked = Git
            .init()
            .setDirectory(folder)
            .call()
            .use { git ->
                File(folder, "Big [1].mp4").writeBytes(ByteArray(BIG))
                File(folder, "Note.md").writeText("A note.")

                val left = LargeFiles.leaveOut(
                    git,
                    git.status().call().untracked,
                    LIMIT
                )

                left to git.status().call().untracked
            }

        assertEquals(
            listOf("Big [1].mp4") to setOf("Note.md"),
            untracked
        )
    }

    // The review of 2026-11-23: a host that took a file that large takes it again; leaving it out deleted it from
    // the repository and from every other device.
    @Test
    fun `a file the remote already holds over the limit stays in the repository when it changes`() {
        val folder = Files.createTempDirectory("notekea-held").toFile()

        val left = Git
            .init()
            .setDirectory(folder)
            .call()
            .use { git ->
                val film = File(folder, "Film.mp4").apply { writeBytes(ByteArray(BIG)) }

                git.add().addFilepattern("Film.mp4").call()

                val pushed = git.commit().setMessage("A film").call()

                git
                    .repository
                    .updateRef("refs/remotes/origin/${git.repository.branch}")
                    .apply { setNewObjectId(pushed) }
                    .update()

                film.writeBytes(ByteArray(BIG + 1))

                LargeFiles.leaveOut(
                    git,
                    git.status().call().modified,
                    LIMIT
                )
            }

        assertEquals(emptyList(), left)
    }

    // The code review of 2026-11-22: a note beside its conflict copy in `.trash` was a conflict
    // for good.
    @Test
    fun `a note and its conflict copy in a hidden folder are not a conflict to settle`() {
        val folder = Files.createTempDirectory("notekea-hidden").toFile()

        val files = listOf("Plan.md", "Plan (conflict).md", ".trash/Old.md", ".trash/Old (conflict).md")

        files.forEach {
            File(folder, it).apply { parentFile.mkdirs() }.writeText("A note.")
        }

        val repository = JGitRepository(JvmAppDispatchers(), Clock.System, NoteLocks())

        assertEquals(
            listOf(RelativePath("Plan.md")),
            runBlocking { repository.conflicts(folder.path) }
        )
    }

    private companion object {
        const val BIG = 2_000
        const val LIMIT = 1_000L
    }
}
