package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class PastedNoteTest {
    private val pasted = "# Setup\n\n```sh\n# install it first\nmake install\n```\n\nSee [[Deploy guide]]."

    private val composeNotes = ComposeNotesUseCase(
        FakeLlmEngine(),
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader(),
        GhostModelJson()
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
            NoteDraft(RelativePath("Install notes.md"), "# Install notes\n\n$pasted\n"),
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
