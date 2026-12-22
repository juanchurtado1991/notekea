package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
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

/** A note made of a pasted text keeps its `# ` lines and its links to notes not written yet. */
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
            TurnTask("make a note Install notes with this:\n$pasted"),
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

    @Test
    fun `a pasted text is marked as the person's own`() = runTest {
        val written = composeNotes(
            ActionStep(ActionKind.CREATE_NOTE, title = "Install notes"),
            TurnTask("make a note Install notes with this:\n$pasted"),
            VAULT,
            emptyList()
        )

        assertEquals(true, (written as Outcome.Success).value.isGiven)
    }
}
