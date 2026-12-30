package app.notekea.feature.chat.domain.answer

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.replies.DescribeVaultUseCase
import app.notekea.feature.suggestions.domain.FindSuggestionsUseCase
import app.notekea.shell.data.chat.SuggestionsForChat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class OverviewRoomTest {
    private val engine = FakeLlmEngine()

    private val describeVault = DescribeVaultUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        SuggestionsForChat(
            FindSuggestionsUseCase(JetBrainsMarkdownLinkFinder(), JetBrainsMarkdownMentionFinder()),
            FakeVaultSettingsReader(),
            FakeLocalCalendar(),
            Clock.System,
            FakeAppDispatchers(Dispatchers.Unconfined)
        ),
        GhostModelJson()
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

        assertEquals(CONTEXT - PROMPT_TOKENS, engine.options.last().maxTokens)
    }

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
