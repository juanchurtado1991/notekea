package app.notekea.tree.domain

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.links.relativeTo
import app.notekea.shell.domain.GetNoteCoverUseCase
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tabs smoke cases on the smoke data: the Playground Vault's folders show the cards and pictures the smoke guide
 * names.
 */
class SmokeTabsTest {
    private val vaultFiles = File(PERSONAL_NOTES)
        .walkTopDown()
        .filter { it.isFile }
        .map { it.relativeTo(File(PERSONAL_NOTES)).invariantSeparatorsPath }
        .filterNot { path ->
            path.split("/").any { it.startsWith(".") }
        }.map { RelativePath(it) }
        .toList() + File(SMOKE_ATTACHMENTS)
        .listFiles()
        .orEmpty()
        .map { RelativePath("attachments/" + it.name) }

    @Test
    fun `1_11-11 Images and files shows the plate on its card, and the attachments grid lists its files`() = runTest {
        val note = RelativePath("Editor/Images and files.md")

        val store = FakeNoteContentStore().apply { texts[note] = File(SMOKE_NOTE).readText() }

        val cover = GetNoteCoverUseCase(
            noteContentStore = store,
            vaultSettingsReader = FakeVaultSettingsReader()
        )(PERSONAL_NOTES, note, vaultFiles)

        val tree = vaultFiles
            .filterNot { it.isMarkdown }
            .fold(VaultTree.EMPTY) { tree, path ->
                tree.withAttachment(
                    NoteFile(path, null, null)
                )
            }

        assertEquals(
            "attachments/Arepas plate.png" to listOf(
                "Arepas plate.png",
                "broken.png",
                "Market photo.jpg",
                "shopping.txt",
                "Weekly menu.pdf"
            ),
            cover?.value to FlattenTreeUseCase(NaturalNameComparator())(
                tree,
                emptySet(),
                TreeSort.NAME,
                RelativePath("attachments")
            ).map { it.shownName }
        )
    }

    companion object {
        private const val PERSONAL_NOTES = "../smoke-data/vaults/Personal Notes"
        private const val SMOKE_ATTACHMENTS = "../smoke-data/attachments"
        private const val SMOKE_NOTE = "../smoke-data/notes/Images and files.md"
    }
}
