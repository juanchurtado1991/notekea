package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileMetadata
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Which failures of a vault's `.obsidian` files fall back to Notekea's defaults, and which are bugs. */
class ObsidianVaultSettingsReaderTest {
    private val testDispatcher = StandardTestDispatcher()
    private val disk = FakeFileSystem()

    @Test
    fun `a settings file that is not JSON falls back to the default`() = runTest(
        testDispatcher
    ) {
        disk.createDirectories(FOLDER)

        disk.write(FOLDER / "app.json") { writeUtf8("{ not json") }

        assertEquals(
            null,
            reader(disk).attachmentFolderPath(VAULT)
        )
    }

    @Test
    fun `a disk that fails falls back to the default`() = runTest(testDispatcher) {
        val failing = failing(IOException("disk"))

        assertEquals(
            null,
            reader(failing).attachmentFolderPath(VAULT)
        )
    }

    @Test
    fun `a bug is not taken for an unreadable file`() = runTest(testDispatcher) {
        val buggy = failing(IllegalStateException("a bug"))

        assertFailsWith<IllegalStateException> {
            reader(buggy).attachmentFolderPath(VAULT)
        }
    }

    private fun reader(fileSystem: FileSystem) = ObsidianVaultSettingsReader(
        fileSystem,
        FakeAppDispatchers(testDispatcher)
    )

    private fun failing(exception: Exception): FileSystem = object : ForwardingFileSystem(
        disk
    ) {
        override fun metadataOrNull(path: Path): FileMetadata? = throw exception
    }

    private companion object {
        const val VAULT = "/vault"
        val FOLDER = "/vault/.obsidian".toPath()
    }
}
