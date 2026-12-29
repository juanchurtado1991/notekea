package app.notekea.shell.domain

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetNoteCoverUseCaseTest {
    private val store = FakeNoteContentStore()
    private val getNoteCover = GetNoteCoverUseCase(
        store,
        FakeVaultSettingsReader()
    )
    private val files = listOf(
        "attachments/plate.png",
        "attachments/menu.pdf",
        "Recipes/corn.jpg"
    ).map(::RelativePath)

    @Test
    fun `a note's cover is the first image it embeds that exists, skipping other files and missing ones`() = runTest {
        val texts = listOf(
            "Intro\n![[menu.pdf]]\n![[gone.png]]\n![[plate.png|200]]\n![[corn.jpg]]",
            "![a corn field](corn.jpg)",
            "[[plate.png]] is only a link\n![[menu.pdf]]",
            "No pictures at all"
        )

        val covers = texts.map { text ->
            store.texts[NOTE] = text
            getNoteCover(VAULT, NOTE, files)?.value
        }

        assertEquals(
            listOf("attachments/plate.png", "Recipes/corn.jpg", null, null),
            covers
        )
    }

    companion object {
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
