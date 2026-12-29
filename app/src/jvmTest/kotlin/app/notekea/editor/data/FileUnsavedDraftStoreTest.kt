package app.notekea.editor.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.UnsavedDraft
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import java.nio.file.Files
import kotlin.concurrent.thread
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The last copies of unsaved text on real files, read by another run of the app. */
@OptIn(ExperimentalPathApi::class)
class FileUnsavedDraftStoreTest {
    private val root = Files.createTempDirectory("notekea-unsaved")
    private val draft = UnsavedDraft("---\ntags: [mine]\n---\r\nMine: ¿sí?\n", "Theirs\n")

    @AfterTest
    fun tearDown() = root.deleteRecursively()

    @Test
    fun `a draft is read back as written by another run, for its note and vault only, until deleted`() = runBlocking {
        val folder = root.resolve("app/unsaved").toOkioPath()
        val isWritten = storeIn(folder).write(VAULT, NOTE, draft)
        val nextRun = storeIn(folder)

        val read = listOf(
            nextRun.read(VAULT, NOTE),
            nextRun.read(VAULT, RelativePath("Other.md")),
            nextRun.read("/vaults/Other", NOTE)
        )

        nextRun.delete(VAULT, NOTE)

        assertEquals(
            listOf(true, draft, null, null, null),
            listOf<Any?>(isWritten) + read + nextRun.read(VAULT, NOTE)
        )
    }

    @Test
    fun `a draft follows its note renamed, and with its folder, the others staying where they are`() = runBlocking {
        val store = storeIn(root.resolve("unsaved").toOkioPath())
        val other = RelativePath("Recipes 2/Arepas.md")
        listOf(NOTE, other).forEach { store.write(VAULT, it, draft) }

        store.move(VAULT, NOTE, RelativePath("Recipes/Reina.md"))
        store.move(VAULT, RelativePath("Recipes"), RelativePath("Food"))

        val places = listOf(NOTE.value, "Recipes/Reina.md", "Food/Reina.md", other.value)
        assertEquals(listOf(null, null, draft, draft), places.map { store.read(VAULT, RelativePath(it)) })
    }

    // Both panes tell the store of a rename: the second could delete what the first had just moved.
    @Test
    fun `a rename told twice waits for the first to end`() = runBlocking {
        val renamed = RelativePath("Recipes/Reina.md")
        val folder = root.resolve("unsaved").toOkioPath()
        storeIn(folder).write(VAULT, NOTE, draft)

        lateinit var store: FileUnsavedDraftStore
        val otherPane = thread(start = false) { runBlocking { store.move(VAULT, NOTE, renamed) } }
        val hasWaited = mutableListOf<Boolean>()
        val disk = object : ForwardingFileSystem(SYSTEM) {
            override fun atomicMove(source: Path, target: Path) {
                if (otherPane.state == Thread.State.NEW) {
                    otherPane.start()
                    otherPane.join(OTHER_PANE_MILLIS)
                    hasWaited += otherPane.isAlive
                }
                super.atomicMove(source, target)
            }
        }
        store = FileUnsavedDraftStore(disk, folder, JvmAppDispatchers())

        store.move(VAULT, NOTE, renamed)
        otherPane.join()

        assertEquals(listOf(true) to draft, hasWaited.toList() to store.read(VAULT, renamed))
    }

    @Test
    fun `a draft that cannot be written says so`() = runBlocking {
        val taken = root.resolve("unsaved").apply { writeText("a file where the folder goes") }

        assertEquals(false, storeIn(taken.toOkioPath()).write(VAULT, NOTE, draft))
    }

    private fun storeIn(folder: Path) = FileUnsavedDraftStore(FileSystem.SYSTEM, folder, JvmAppDispatchers())

    private companion object {
        val NOTE = RelativePath("Recipes/Arepas.md")
        const val OTHER_PANE_MILLIS = 1_000L
        const val VAULT = "/vaults/Personal Notes"
    }
}
