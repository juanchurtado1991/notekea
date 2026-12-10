package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.ChatTranscript
import kotlin.test.Test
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
}
