package app.notekea.editor.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.UnsavedDraft
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import java.nio.file.Files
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

    @Test
    fun `a draft that cannot be written says so`() = runBlocking {
        val taken = root.resolve("unsaved").apply { writeText("a file where the folder goes") }

        assertEquals(false, storeIn(taken.toOkioPath()).write(VAULT, NOTE, draft))
    }

    private fun storeIn(folder: Path) = FileUnsavedDraftStore(FileSystem.SYSTEM, folder, JvmAppDispatchers())

    private companion object {
        val NOTE = RelativePath("Recipes/Arepas.md")
        const val VAULT = "/vaults/Personal Notes"
    }
}
