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

/** The overview's reply is never given more room than the context leaves after its prompt (review 2026-12-19, L6). */
class OverviewRoomTest {
    private val engine = FakeLlmEngine()

    private val describeVault = DescribeVaultUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
        vaultFindings = SuggestionsForChat(
            findSuggestions = FindSuggestionsUseCase(
                linkFinder = JetBrainsMarkdownLinkFinder(),
                mentionFinder = JetBrainsMarkdownMentionFinder()
            ),
            vaultSettingsReader = FakeVaultSettingsReader(),
            localCalendar = FakeLocalCalendar(),
            clock = Clock.System,
            dispatchers = FakeAppDispatchers(dispatcher = Dispatchers.Unconfined)
        )
    )

    @Test
    fun `a prompt that leaves less than the usual room gets only what is left`() = runTest {
        engine.readiness = Outcome.Success(value = LlmModelInfo(contextTokens = CONTEXT))
        engine.tokensOf = { PROMPT_TOKENS }

        describeVault(
            question = "what is in my vault?",
            vaultPath = VAULT,
            notes = listOf(entry(path = "Recipes/Arepas.md"))
        ).toList()

        assertEquals(
            expected = CONTEXT - PROMPT_TOKENS,
            actual = engine.options.last().maxTokens
        )
    }

    private companion object {
        const val CONTEXT = 4_096
        const val PROMPT_TOKENS = 3_996
    }
}
