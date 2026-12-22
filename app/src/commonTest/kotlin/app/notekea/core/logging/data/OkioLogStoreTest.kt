package app.notekea.core.logging.data

import app.notekea.core.domain.FakeAppDispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

class OkioLogStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fileSystem = FakeFileSystem().apply { createDirectories(LOGS) }

    @Test
    fun `the recent lines come from the oldest file to the current one, the last ones kept`() = runTest(
        testDispatcher
    ) {
        write("notekea.2.log", "a1\na2\n")

        write("notekea.1.log", "b1\n\nb2\n")

        write("notekea.log", "c1\nc2\n")

        assertEquals(
            listOf("a2", "b1", "b2", "c1", "c2"),
            store().recentLines(5)
        )
    }

    @Test
    fun `no log folder reads as no lines`() = runTest(testDispatcher) {
        assertEquals(
            emptyList(),
            OkioLogStore(
                fileSystem = FakeFileSystem(),
                dispatchers = FakeAppDispatchers(testDispatcher),
                appDataDirectory = APP_DATA
            ).recentLines(10)
        )
    }

    private fun store() = OkioLogStore(
        fileSystem,
        FakeAppDispatchers(testDispatcher),
        APP_DATA
    )

    private fun write(name: String, text: String) {
        fileSystem.write(LOGS / name) { writeUtf8(text) }
    }

    private companion object {
        const val APP_DATA = "/home/ana/.local/share/Notekea"
        val LOGS = APP_DATA.toPath() / LogFiles.FOLDER
    }
}
