package app.notekea.shell.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GetNoteCoverUseCaseTest {
    private val store = FakeNoteContentStore()
    private val getNoteCover = GetNoteCoverUseCase(store, FakeVaultSettingsReader())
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

        assertEquals(listOf("attachments/plate.png", "Recipes/corn.jpg", null, null), covers)
    }

    companion object {
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
