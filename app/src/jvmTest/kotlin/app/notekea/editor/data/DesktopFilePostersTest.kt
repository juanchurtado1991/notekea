package app.notekea.editor.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okio.FileHandle
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toOkioPath
import okio.Sink
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The pictures kept on disk: each made once, and never kept in part. */
@OptIn(ExperimentalPathApi::class)
class DesktopFilePostersTest {
    private val root = Files.createTempDirectory("notekea-kept-posters")
    private val folder = root.resolve("posters")
    private var made = 0

    @AfterTest
    fun deleteRoot() {
        root.deleteRecursively()
    }

    @Test
    fun `a picture cut by a full disk is shown and not kept, and one kept whole is not made again`() {
        Files.write(root.resolve(MENU.value), byteArrayOf(1))

        val shown = listOf(FullDisk(), FileSystem.SYSTEM, FileSystem.SYSTEM).map { disk ->
            runBlocking { postersOn(disk).of(root.toString(), MENU) }?.decodeToString() to made
        }

        assertEquals(listOf<Pair<String?, Int>>(PICTURE to 1, PICTURE to 2, PICTURE to 2), shown)
        assertEquals(1, Files.list(folder).use { it.count() }.toInt())
    }

    private fun postersOn(disk: FileSystem) = DesktopFilePosters(
        disk,
        folder.toOkioPath(),
        { _, _ ->
            made++
            PICTURE.toByteArray()
        },
        { _, _ -> null },
        FakeAppDispatchers(Dispatchers.IO)
    )

    /** A disk that takes the start of what is written and no more. */
    private class FullDisk : ForwardingFileSystem(SYSTEM) {
        override fun openReadWrite(file: Path, mustCreate: Boolean, mustExist: Boolean): FileHandle {
            startOf(file)
            throw IOException(FULL)
        }

        override fun sink(file: Path, mustCreate: Boolean): Sink {
            startOf(file)
            throw IOException(FULL)
        }

        private fun startOf(file: Path) = SYSTEM.write(file) { writeUtf8(START) }
    }

    private companion object {
        const val FULL = "No space left on device"
        const val PICTURE = "a picture"
        const val START = "a"
        val MENU = RelativePath("menu.pdf")
    }
}
