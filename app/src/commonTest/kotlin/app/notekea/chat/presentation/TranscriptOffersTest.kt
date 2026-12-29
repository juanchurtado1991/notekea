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
import app.notekea.core.web.domain.WebSearchProblem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** The transcript names the buttons left under an answer. */
class TranscriptOffersTest {
    private val transcript = ChatTranscript(ResourceReplyLines())

    @Test
    fun `the transcript names the buttons left under an answer`() = runTest {
        val entry = ChatEntry(
            1,
            "look up online what the 4 rules in Deep Work are",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "Work deeply, embrace boredom, quit social media, drain the shallows.",
            emptyList(),
            null,
            TurnOutcome.ANSWERED,
            null,
            canSearchWeb = true,
            isSaveOffered = true
        )

        val written = transcript.of(ChatState(listOf(entry)))

        val offered = "Offered: search the web; keep what the web said as a note"
        assertTrue(offered in written)
    }

    // Held-out 10, 2026-12-12: a not found turn read as one that said nothing, though the chat shows its line, in
    // the reply's language.
    @Test
    fun `the transcript writes the line the chat shows for a turn not found, in its language`() = runTest {
        val questions = listOf("a q hora abre el castillo de sintra?", "when does the castle in Sintra open?")

        val shown = questions.map { question ->
            val entry = ChatEntry(
                1,
                question,
                ChatScope.VAULT,
                ChatStep.WRITING,
                "",
                emptyList(),
                null,
                TurnOutcome.NOT_FOUND,
                null,
                canSearchWeb = true
            )

            transcript
                .of(state = ChatState(listOf(entry)))
                .lines()
                .single { it.startsWith("Shown:") }
        }

        assertEquals(
            listOf(
                "Shown: No encontré esto en tus notas.",
                "Shown: I couldn't find this in your notes."
            ),
            shown
        )
    }

    // Holdout web 6, 2026-12-12: the chat says it does not search for a private person, and the report says so too.
    @Test
    fun `the transcript writes the line the chat shows for a private person not searched`() = runTest {
        val entry = ChatEntry(
            1,
            "find my neighbour's phone number online",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "",
            emptyList(),
            null,
            TurnOutcome.NOT_FOUND,
            null,
            isPersonWithheld = true
        )

        val written = transcript.of(ChatState(listOf(entry)))

        val shown = "Shown: I don't look up private people on the web."
        assertTrue(shown in written)
    }

    // The sealed conversations of 2026-12-28: with no connection the chat said only that the notes lack it.
    @Test
    fun `the transcript writes the line the chat shows for a web that could not be reached`() = runTest {
        val entry = ChatEntry(
            1,
            "schau im Internet nach, wann die Fähre fährt",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "",
            emptyList(),
            null,
            TurnOutcome.NOT_FOUND,
            null,
            webProblem = WebSearchProblem.OFFLINE
        )

        val shown = "Shown: I couldn't reach the web. Check the connection and ask me again."
        assertTrue(shown in transcript.of(ChatState(listOf(entry))))
    }

    // Suite3 16 (batch 17f, 2026-12-12): the cards an action proposed were cut at 200 characters, so a report showed
    // two of them and no one could tell whether the rest were right.
    @Test
    fun `the transcript writes an action's text whole`() = runTest {
        val cards = (1..12).joinToString("\n") { "Question $it?::Answer $it" }

        val entry = ChatEntry(
            1,
            "hazme tarjetas de la receta de arepas",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "",
            emptyList(),
            null,
            TurnOutcome.ACTED,
            null,
            ChatAction(
                ActionStatus.DONE,
                steps = listOf(ActionStep(ActionKind.MAKE_CARDS, text = cards))
            )
        )

        val written = transcript.of(ChatState(listOf(entry)))
        assertTrue("\n    Question 12?::Answer 12" in written)
    }

    // A fresh batch, 2026-12-13: a note written from notes showed as "writes Focus.md", its text nowhere.
    @Test
    fun `the transcript writes a new note's text whole`() = runTest {
        val draft = NoteDraft(
            RelativePath("Focus.md"),
            "# Focus\n\nMeetings fragment deep work."
        )

        val entry = ChatEntry(
            1,
            "write a new note called Focus",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "",
            emptyList(),
            null,
            TurnOutcome.ACTED,
            null,
            ChatAction(
                ActionStatus.PROPOSED,
                steps = listOf(
                    ActionStep(ActionKind.WRITE_FROM_NOTES, content = listOf(draft))
                )
            )
        )

        val written = transcript.of(ChatState(listOf(entry)))
        val note = "writes Focus.md:\n    # Focus\n    \n    Meetings fragment deep work."
        assertTrue(note in written)
    }
}
