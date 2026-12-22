package app.notekea.sync.data

import app.notekea.core.domain.FakeAppDispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

/** A vault's size: its files in every folder, its Git history not, as GitHub's 1 GB is warned of from it. */
class OkioVaultSizesTest {
    private val dispatcher = StandardTestDispatcher()
    private val fileSystem = FakeFileSystem()

    @Test
    fun `every file of every folder counts, the git folder does not`() = runTest(dispatcher) {
        val vault = "/home/ana/notes".toPath()
        fileSystem.createDirectories(vault / "Videos" / "Trips")
        fileSystem.createDirectories(vault / ".git" / "objects")
        fileSystem.write(vault / "Welcome.md") { writeUtf8("12345") }

        fileSystem.write(vault / "Videos" / "Trips" / "Lisbon.mp4") {
            write(ByteArray(100))
        }

        fileSystem
            .write(vault / ".git" / "objects" / "pack") { write(ByteArray(1_000)) }

        val sizes = OkioVaultSizes(
            fileSystem,
            FakeAppDispatchers(dispatcher)
        )

        assertEquals(
            105L,
            sizes.bytesOf(vault.toString())
        )
    }
}
