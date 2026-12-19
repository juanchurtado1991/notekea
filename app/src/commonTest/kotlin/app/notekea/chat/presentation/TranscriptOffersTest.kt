package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.ChatTranscript
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The third held-out batch, 2026-12-10: a copied chat did not say whether keeping the web's answer or a search was
 * offered, so no report could tell. The transcript names the buttons left under an answer.
 */
class TranscriptOffersTest {
    @Test
    fun `the transcript names the buttons left under an answer`() {
        val entry = ChatEntry(
            id = 1,
            question = "look up online what the 4 rules in Deep Work are",
            scope = ChatScope.VAULT,
            step = ChatStep.DONE,
            answer = "Work deeply, embrace boredom, quit social media, drain the shallows.",
            sources = emptyList(),
            scopeName = null,
            outcome = TurnOutcome.ANSWERED,
            error = null,
            canSearchWeb = true,
            isSaveOffered = true
        )

        val transcript = ChatTranscript.of(state = ChatState(entries = listOf(entry)))

        val offered = "Offered: search the web; keep what the web said as a note"
        assertTrue(actual = offered in transcript)
    }

    // Held-out 10, 2026-12-12: a not found turn read as one that said nothing, though the chat shows its line, in
    // the reply's language.
    @Test
    fun `the transcript writes the line the chat shows for a turn not found, in its language`() {
        val questions =
            listOf("a q hora abre el castillo de sintra?", "when does the castle in Sintra open?")

        val shown = questions.map { question ->
            val entry = ChatEntry(
                id = 1,
                question = question,
                scope = ChatScope.VAULT,
                step = ChatStep.DONE,
                answer = "",
                sources = emptyList(),
                scopeName = null,
                outcome = TurnOutcome.NOT_FOUND,
                error = null,
                canSearchWeb = true
            )

            ChatTranscript
                .of(state = ChatState(entries = listOf(entry)))
                .lines()
                .single { it.startsWith(prefix = "Shown:") }
        }

        assertEquals(
            expected = listOf(
                "Shown: No encontré esto en tus notas.",
                "Shown: I couldn't find this in your notes."
            ),
            actual = shown
        )
    }

    // Holdout web 6, 2026-12-12: the chat says it does not search for a private person, and the report says so too.
    @Test
    fun `the transcript writes the line the chat shows for a private person not searched`() {
        val entry = ChatEntry(
            id = 1,
            question = "find my neighbour's phone number online",
            scope = ChatScope.VAULT,
            step = ChatStep.DONE,
            answer = "",
            sources = emptyList(),
            scopeName = null,
            outcome = TurnOutcome.NOT_FOUND,
            error = null,
            isPersonWithheld = true
        )

        val transcript = ChatTranscript.of(state = ChatState(entries = listOf(entry)))

        val shown = "Shown: I don't look up private people on the web."
        assertTrue(actual = shown in transcript)
    }

    // Suite3 16 (batch 17f, 2026-12-12): the cards an action proposed were cut at 200 characters, so a report showed
    // two of them and no one could tell whether the rest were right.
    @Test
    fun `the transcript writes an action's text whole`() {
        val cards = (1..12).joinToString(separator = "\n") { "Question $it?::Answer $it" }

        val entry = ChatEntry(
            id = 1,
            question = "hazme tarjetas de la receta de arepas",
            scope = ChatScope.VAULT,
            step = ChatStep.DONE,
            answer = "",
            sources = emptyList(),
            scopeName = null,
            outcome = TurnOutcome.ACTED,
            error = null,
            action = ChatAction(
                status = ActionStatus.DONE,
                steps = listOf(ActionStep(kind = ActionKind.MAKE_CARDS, text = cards))
            )
        )

        val transcript = ChatTranscript.of(state = ChatState(entries = listOf(entry)))
        assertTrue(actual = "\n    Question 12?::Answer 12" in transcript)
    }

    // A fresh batch, 2026-12-13: a note written from notes showed as "writes Focus.md", its text nowhere.
    @Test
    fun `the transcript writes a new note's text whole`() {
        val draft = NoteDraft(
            path = RelativePath(value = "Focus.md"),
            text = "# Focus\n\nMeetings fragment deep work."
        )

        val entry = ChatEntry(
            id = 1,
            question = "write a new note called Focus",
            scope = ChatScope.VAULT,
            step = ChatStep.DONE,
            answer = "",
            sources = emptyList(),
            scopeName = null,
            outcome = TurnOutcome.ACTED,
            error = null,
            action = ChatAction(
                status = ActionStatus.PROPOSED,
                steps = listOf(
                    ActionStep(kind = ActionKind.WRITE_FROM_NOTES, content = listOf(draft))
                )
            )
        )

        val transcript = ChatTranscript.of(state = ChatState(entries = listOf(entry)))
        val written = "writes Focus.md:\n    # Focus\n    \n    Meetings fragment deep work."
        assertTrue(actual = written in transcript)
    }
}
