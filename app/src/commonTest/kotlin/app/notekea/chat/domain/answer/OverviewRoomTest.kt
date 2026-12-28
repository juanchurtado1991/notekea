package app.notekea.chat.domain.answer

import app.notekea.chat.domain.replies.DescribeVaultUseCase
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.shell.data.chat.SuggestionsForChat
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/** The overview's reply: its room, never more than the context leaves after its prompt, and its links. */
class OverviewRoomTest {
    private val engine = FakeLlmEngine()

    private val describeVault = DescribeVaultUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        SuggestionsForChat(
            FindSuggestionsUseCase(
                JetBrainsMarkdownLinkFinder(),
                JetBrainsMarkdownMentionFinder()
            ),
            FakeVaultSettingsReader(),
            FakeLocalCalendar(),
            Clock.System,
            FakeAppDispatchers(Dispatchers.Unconfined)
        )
    )

    @Test
    fun `a prompt that leaves less than the usual room gets only what is left`() = runTest {
        engine.readiness = Outcome.Success(LlmModelInfo(contextTokens = CONTEXT))
        engine.tokensOf = { PROMPT_TOKENS }

        describeVault(
            "what is in my vault?",
            VAULT,
            listOf(entry("Recipes/Arepas.md"))
        ).toList()

        assertEquals(
            CONTEXT - PROMPT_TOKENS,
            engine.options.last().maxTokens
        )
    }

    // Case 3.3-10 (2026-12-28): the overview's reply was the one no rule looked at the links of.
    @Test
    fun `a note linked as a web address is told by its name`() = runTest {
        engine.reply = { "Ada [Recipes/Pasta e fagioli](https://Recipes/Pasta e fagioli)." }

        val said = describeVault(
            "apa isi catatanku?",
            VAULT,
            listOf(entry("Recipes/Pasta e fagioli.md"))
        ).toList().last()

        assertEquals("Ada Recipes/Pasta e fagioli.", (said as AnswerStep.Done).answer.text)
    }

    private companion object {
        const val CONTEXT = 4_096
        const val PROMPT_TOKENS = 3_996
    }
}
