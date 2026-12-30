package app.notekea.feature.sync.data

import app.notekea.core.common.FakeAppDispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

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

        val sizes = OkioVaultSizes(fileSystem, FakeAppDispatchers(dispatcher))

        assertEquals(105L, sizes.bytesOf(vault.toString()))
    }
}
