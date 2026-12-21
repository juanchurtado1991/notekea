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
        fileSystem = FakeFileSystem(),
        dispatchers = FakeAppDispatchers(dispatcher = StandardTestDispatcher())
    )

    @Test
    fun `a file is inside the vault only under its folder, not in one whose name starts the same`() {
        assertEquals(
            expected = listOf(RelativePath(value = "pics/pic.png"), null, null, null),
            actual = listOf(
                "/home/me/notes/pics/pic.png",
                "/home/me/notes-old/pic.png",
                "/home/me/notes",
                "/home/me/notes/../pic.png"
            ).map { store.pathInVault(vaultPath = "/home/me/notes", absolutePath = it) }
        )
    }

    // The code review of 2026-12-11: a file that appeared after its name was checked made the write fail, and the
    // failure then removed it, another writer's picture.
    @Test
    fun `a file that appears after its name was checked stays as the other writer wrote it`() =
        runTest {
            val fake = FakeFileSystem()
            val picture = VAULT.toPath() / PICTURE

            fake.createDirectories(dir = VAULT.toPath())
            fake.write(file = picture) { writeUtf8(string = THEIRS) }

            // As if the other writer's file were not there yet when the name was checked.
            val racing = object : ForwardingFileSystem(delegate = fake) {
                override fun metadataOrNull(path: Path): FileMetadata? =
                    if (path == picture) null else super.metadataOrNull(path = path)
            }

            val dispatcher = StandardTestDispatcher(scheduler = testScheduler)

            val outcome = OkioAttachmentStore(
                fileSystem = racing,
                dispatchers = FakeAppDispatchers(dispatcher = dispatcher)
            ).write(
                vaultPath = VAULT,
                path = RelativePath(value = PICTURE),
                bytes = "mine".encodeToByteArray()
            )

            val failed = Outcome.Failure(error = NotesError.OperationFailed(path = PICTURE))

            assertEquals(
                expected = failed to THEIRS,
                actual = outcome to fake.read(file = picture) { readUtf8() }
            )
        }

    private companion object {
        const val PICTURE = "Pasted image.png"
        const val THEIRS = "theirs"
        const val VAULT = "/vault"
    }
}
