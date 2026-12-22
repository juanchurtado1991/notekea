package app.notekea.chat.presentation

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.loop.LoopTools
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.replies.AnswerHelpUseCase
import app.notekea.chat.domain.replies.ConverseUseCase
import app.notekea.chat.domain.replies.DescribeVaultUseCase
import app.notekea.chat.domain.replies.HelpGuide
import app.notekea.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.domain.writing.PageProblem
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.chat.presentation.viewmodel.ChatSources
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.shell.data.chat.SuggestionsForChat
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import kotlinx.coroutines.Dispatchers
import kotlin.time.Clock

/**
 * A [ChatViewModel] of the real use cases over fakes, as the chat's tests build it; [guide] is the app's guide. A
 * request of the whole vault goes to the real loop, over the app's toolsets unless a test passes its own [toolsets].
 */
internal fun chatViewModel(
    engine: FakeLlmEngine,
    store: FakeNoteContentStore,
    index: FakeVectorIndex,
    embedder: FakeTextEmbedder,
    runner: FakeActionRunner,
    history: ChatHistoryStore,
    clipboard: FakeTextClipboard,
    guide: HelpGuide = HelpGuide(emptyList()),
    clock: Clock = Clock.System,
    clipper: WebPageClipper? = null,
    sourceSites: SourceSites? = null,
    toolsets: Toolsets? = null,
    preferences: AppPreferencesStore = FakeAppPreferencesStore(),
    documentReader: DocumentReader? = null
): ChatViewModel {
    val cache = NoteTextCache(store)

    val passages = PassageSearch(
        embedder,
        index,
        cache,
        engine
    )

    val pages = pagePassagesOf(engine, embedder, index)

    val tools = toolsets ?: LoopTools(
        engine,
        passages,
        cache,
        runner,
        { Outcome.Failure(PageProblem.OFFLINE) },
        pages,
        JetBrainsMarkdownLinkFinder(),
        { _, _ -> Outcome.Failure(WebSearchProblem.OFFLINE) }
    ).toolsets()

    return ChatViewModel(
        VAULT,
        ConverseUseCase(engine, cache),
        AnswerHelpUseCase(
            engine,
            { guide }
        ),
        DescribeVaultUseCase(
            engine,
            cache,
            SuggestionsForChat(
                FindSuggestionsUseCase(
                    JetBrainsMarkdownLinkFinder(),
                    JetBrainsMarkdownMentionFinder()
                ),
                FakeVaultSettingsReader(),
                FakeLocalCalendar(),
                clock,
                FakeAppDispatchers(Dispatchers.Unconfined)
            )
        ),
        PreviewPlatformConventions.linux,
        CompactChatUseCase(engine),
        runner,
        FakeLocalCalendar(),
        clock,
        history,
        clipboard,
        engine,
        ChatSources(
            AnswerFromPagesUseCase(engine),
            sourceSites
        ),
        loopTurn(engine, cache, tools, clipper = clipper),
        TurnRouter(engine, GhostModelJson()),
        preferences,
        documentReader
    )
}
