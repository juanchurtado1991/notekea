package app.notekea.core.notes.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.FileMetadata
import okio.ForwardingFileSystem
import okio.ForwardingSource
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

class OkioAttachmentStoreTest {
    private val store = OkioAttachmentStore(FakeFileSystem(), FakeAppDispatchers(StandardTestDispatcher()))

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

        val outcome = OkioAttachmentStore(fileSystem = racing, dispatchers = FakeAppDispatchers(dispatcher)).write(
            VAULT,
            RelativePath(PICTURE),
            "mine".encodeToByteArray()
        )

        val failed = Outcome.Failure(NotesError.OperationFailed(PICTURE))

        assertEquals(failed to THEIRS, outcome to fake.read(picture) { readUtf8() })
    }

    @Test
    fun `a copy stopped half way leaves nothing under the file's name`() = runTest {
        val fake = FakeFileSystem()
        val target = VAULT.toPath() / PICTURE
        fake.createDirectories(VAULT.toPath())
        val film = "whole film ".repeat(2_000)
        fake.write("/film.mp4".toPath()) { writeUtf8(film) }
        val seen = mutableListOf<Long?>()

        // What a power cut would leave as each byte is read.
        val watched = object : ForwardingFileSystem(fake) {
            override fun source(file: Path) = object : ForwardingSource(fake.source(file)) {
                override fun read(sink: Buffer, byteCount: Long): Long {
                    seen += fake.metadataOrNull(target)?.size
                    return super.read(sink, 1L)
                }
            }
        }

        val store = OkioAttachmentStore(watched, FakeAppDispatchers(StandardTestDispatcher(testScheduler)))
        val copied = store.copy(VAULT, "/film.mp4", RelativePath(PICTURE))

        assertEquals(
            Triple(Outcome.Success(Unit), setOf<Long?>(null), film),
            Triple(copied, seen.toSet(), fake.read(target) { readUtf8() })
        )
    }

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
