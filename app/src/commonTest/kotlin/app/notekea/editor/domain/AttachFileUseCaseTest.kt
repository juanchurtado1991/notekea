package app.notekea.editor.domain

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.domain.FakeAttachmentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class AttachFileUseCaseTest {
    private val fileOperations = FakeNoteFileOperations()
    private val store = FakeAttachmentStore(fileOperations)
    private val settings = FakeVaultSettingsReader()
    private val attachFile = AttachFileUseCase(
        store,
        settings,
        fileOperations,
        FakeLocalCalendar(),
        FakeClock(Instant.parse("2026-10-26T14:30:05Z"))
    )

    @Test
    fun `a pasted image is saved in the attachments folder as Obsidian names it, numbered when the name is taken`() =
        runTest {
            val first = attachFile(
                VAULT,
                NOTE,
                attachFile.pastedImage(PNG)
            )

            val second = attachFile(
                VAULT,
                NOTE,
                attachFile.pastedImage(PNG)
            )

            assertEquals(
                listOf(
                    "attachments/Pasted image 20261026143005.png",
                    "attachments/Pasted image 20261026143005 1.png"
                ),
                listOf(first, second).map { (it as Outcome.Success).value.value }
            )
        }

    @Test
    fun `a chart made from a note goes in the charts folder, not the attachments'`() = runTest {
        val chart = AttachmentSource.Content("Orders.canvas", PNG)
        val made = attachFile(VAULT, NOTE, chart)

        assertEquals(
            "charts/Orders.canvas",
            (made as Outcome.Success).value.value
        )
    }

    @Test
    fun `an outside file is copied next to the note when Obsidian says so, one inside is linked in place`() = runTest {
        settings.attachmentFolder = "./"
        store.outside["/home/ana/Downloads/menu.pdf"] = PNG

        val copied = attachFile(
            VAULT,
            NOTE,
            AttachmentSource.File("/home/ana/Downloads/menu.pdf")
        )

        val inside = attachFile(
            VAULT,
            NOTE,
            AttachmentSource.File("$VAULT/Travel/lisbon.jpg")
        )

        assertEquals(
            listOf("Recipes/menu.pdf", "Travel/lisbon.jpg"),
            listOf(copied, inside).map { (it as Outcome.Success).value.value }
        )

        assertEquals(
            setOf(RelativePath("Recipes/menu.pdf")),
            store.contents.keys
        )
    }

    // A file such as `Game [0100][v0].nsp` cannot be embedded as `![[Game [0100][v0].nsp]]`: the first `]]` ends
    // that link, which shows as broken.
    @Test
    fun `a file whose name would end its embed is saved under a name the embed can hold`() = runTest {
        store.outside["/home/ana/Downloads/Game [0100][v0] #1 | demo.nsp"] = PNG

        val copied = attachFile(
            VAULT,
            NOTE,
            AttachmentSource.File(
                "/home/ana/Downloads/Game [0100][v0] #1 | demo.nsp"
            )
        )

        assertEquals(
            "attachments/Game (0100)(v0) 1 demo.nsp",
            (copied as Outcome.Success).value.value
        )
    }

    // "Report: May.pdf" kept its colon, which no name on Windows takes: a vault synced there could not hold it.
    @Test
    fun `an attached file loses from its name what Windows or an embed cannot hold`() = runTest {
        val names = listOf("Report: May.pdf", "a?b*c.png", "plan [v2] #3|final.png").map { name ->
            (attachFile(VAULT, NOTE, AttachmentSource.Content(name, PNG)) as Outcome.Success).value.name
        }

        assertEquals(listOf("Report May.pdf", "a b c.png", "plan (v2) 3 final.png"), names)
    }

    // "?.png" became "png", a file of no kind.
    @Test
    fun `a file whose name has nothing left is still a file of its kind`() = runTest {
        val names = listOf("?.png", "#.png", "notes").map { name ->
            (attachFile(VAULT, NOTE, AttachmentSource.Content(name, PNG)) as Outcome.Success).value.name
        }

        assertEquals(listOf("Untitled.png", "Untitled 1.png", "notes"), names)
    }

    companion object {
        private const val VAULT = "/home/ana/Notes"
        private val NOTE = RelativePath("Recipes/Arepas.md")
        private val PNG = byteArrayOf(1, 2, 3)
    }
}
