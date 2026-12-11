package app.notekea.chat.domain.plan

import app.notekea.chat.data.GhostTextNotesReader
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
 * The code review of 2026-12-11: the text a person pastes into a new note is written as they wrote it. Cleaned as the
 * model's text, it lost a comment of its code block, a later heading and a link to a note still to write.
 */
class PastedNoteTextTest {
    private val composeNotes = ComposeNotesUseCase(
        llmEngine = FakeLlmEngine(),
        noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
        notesReader = GhostTextNotesReader()
    )

    @Test
    fun `a pasted text keeps its headings, the ones in a code block too, and its links to notes not there`() =
        runTest {
            val pasted = "```bash\n# install deps\nnpm i\n```\n# Part 2\nSee [[Future idea]] later."

            val composed = composeNotes(
                step = ActionStep(kind = ActionKind.CREATE_NOTE, title = "Setup"),
                request = "crea una nota Setup con:\n$pasted",
                vaultPath = VAULT,
                notes = listOf(entry(path = "Home.md"))
            )

            assertEquals(
                expected = NoteDraft(
                    path = RelativePath(value = "Setup.md"),
                    text = "# Setup\n\n$pasted\n"
                ),
                actual = (composed as Outcome.Success).value.content.single()
            )
        }
}
