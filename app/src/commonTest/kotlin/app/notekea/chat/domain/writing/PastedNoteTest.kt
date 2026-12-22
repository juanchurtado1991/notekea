package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The review of 2026-12-19 (T4): a note made of a pasted text went through the cleaning of the model's notes, which
 * dropped its `# ` lines (its headings, a comment in its code) and unlinked its links to notes not written yet.
 */
class PastedNoteTest {
    private val pasted = "# Setup\n\n```sh\n# install it first\nmake install\n```\n\nSee [[Deploy guide]]."

    private val composeNotes = ComposeNotesUseCase(
        FakeLlmEngine(),
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader()
    )

    @Test
    fun `a pasted text is the note's text as written, its headings, code and links kept`() = runTest {
        val written = composeNotes(
            ActionStep(ActionKind.CREATE_NOTE, title = "Install notes"),
            "make a note Install notes with this:\n$pasted",
            VAULT,
            listOf(entry("Home.md"))
        )

        assertEquals(
            NoteDraft(
                RelativePath("Install notes.md"),
                "# Install notes\n\n$pasted\n"
            ),
            (written as Outcome.Success).value.content.single()
        )
    }
}
