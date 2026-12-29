package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileMetadata
import okio.ForwardingFileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

class OkioAttachmentStoreTest {
    private val store = OkioAttachmentStore(
        FakeFileSystem(),
        FakeAppDispatchers(StandardTestDispatcher())
    )

    @Test
    fun `a file is inside the vault only under its folder, not in one whose name starts the same`() {
        assertEquals(
            listOf(RelativePath("pics/pic.png"), null, null, null),
            listOf(
                "/home/me/notes/pics/pic.png",
                "/home/me/notes-old/pic.png",
                "/home/me/notes",
                "/home/me/notes/../pic.png"
            ).map { store.pathInVault("/home/me/notes", it) }
        )
    }

    // The code review of 2026-12-11: a file that appeared after its name was checked made the write fail, and the
    // failure then removed it, another writer's picture.
    @Test
    fun `a file that appears after its name was checked stays as the other writer wrote it`() = runTest {
        val fake = FakeFileSystem()
        val picture = VAULT.toPath() / PICTURE

        fake.createDirectories(VAULT.toPath())
        fake.write(picture) { writeUtf8(THEIRS) }

        // As if the other writer's file were not there yet when the name was checked.
        val racing = object : ForwardingFileSystem(fake) {
            override fun metadataOrNull(path: Path): FileMetadata? =
                if (path == picture) null else super.metadataOrNull(path)
        }

        val dispatcher = StandardTestDispatcher(testScheduler)

        val outcome = OkioAttachmentStore(
            fileSystem = racing,
            dispatchers = FakeAppDispatchers(dispatcher)
        ).write(
            VAULT,
            RelativePath(PICTURE),
            "mine".encodeToByteArray()
        )

        val failed = Outcome.Failure(NotesError.OperationFailed(PICTURE))

        assertEquals(
            failed to THEIRS,
            outcome to fake.read(picture) { readUtf8() }
        )
    }

    // A vault opened through a link to its folder copied into itself every picture picked by its real path.
    @Test
    fun `a file is inside the vault by whichever of its paths, the link's or the folder's own`() {
        val fake = FakeFileSystem().apply { emulateUnix() }
        fake.createDirectories("/disk/notes/pics".toPath())
        fake.write("/disk/notes/pics/pic.png".toPath()) { writeUtf8("pic") }
        fake.createDirectories("/home/me".toPath())
        fake.createSymlink("/home/me/notes".toPath(), "/disk/notes".toPath())
        val linked = OkioAttachmentStore(fake, FakeAppDispatchers(StandardTestDispatcher()))
        val picture = RelativePath("pics/pic.png")

        assertEquals(
            listOf(picture, picture, null),
            listOf(
                linked.pathInVault("/home/me/notes", "/disk/notes/pics/pic.png"),
                linked.pathInVault("/disk/notes", "/home/me/notes/pics/pic.png"),
                linked.pathInVault("/home/me/notes", "/disk/other.png")
            )
        )
    }

    private companion object {
        const val PICTURE = "Pasted image.png"
        const val THEIRS = "theirs"
        const val VAULT = "/vault"
    }
}
