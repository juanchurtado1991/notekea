package app.notekea.feature.chat.presentation

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.ChatHistoryStore
import app.notekea.feature.chat.domain.CompactChatUseCase
import app.notekea.feature.chat.domain.FakeChatHistoryStore
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.language.FakeReplyLines
import app.notekea.feature.chat.domain.loop.LoopTools
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.replies.AnswerHelpUseCase
import app.notekea.feature.chat.domain.replies.ConverseUseCase
import app.notekea.feature.chat.domain.replies.DescribeVaultUseCase
import app.notekea.feature.chat.domain.replies.HelpGuide
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.feature.chat.domain.sources.FakeSourceSites
import app.notekea.feature.chat.domain.sources.SourceSites
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.turn.loopTurn
import app.notekea.feature.chat.domain.understand.TurnRouter
import app.notekea.feature.chat.domain.writing.WebPageClipper
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.suggestions.domain.FindSuggestionsUseCase
import app.notekea.shell.data.chat.SuggestionsForChat
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers

internal object NoDocuments : DocumentReader {
    override suspend fun read(
        vaultPath: String,
        path: RelativePath,
        format: DocumentFormat?
    ): Outcome<DocumentText, DocumentError> = Outcome.Failure(DocumentError.NoText)
}

internal fun chatViewModel(
    engine: FakeLlmEngine,
    store: FakeNoteContentStore = FakeNoteContentStore(),
    index: FakeVectorIndex = FakeVectorIndex(),
    embedder: FakeTextEmbedder = FakeTextEmbedder(),
    runner: FakeActionRunner = FakeActionRunner(),
    history: ChatHistoryStore = FakeChatHistoryStore(),
    clipboard: FakeTextClipboard = FakeTextClipboard(),
    guide: HelpGuide = HelpGuide(emptyList()),
    clock: Clock = Clock.System,
    clipper: WebPageClipper? = null,
    sourceSites: SourceSites = FakeSourceSites(sites = emptyList()),
    toolsets: Toolsets? = null,
    preferences: AppPreferencesStore = FakeAppPreferencesStore(),
    documentReader: DocumentReader = NoDocuments,
    work: CoroutineContext = EmptyCoroutineContext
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
        AnswerHelpUseCase(engine, { guide }, GhostModelJson()),
        DescribeVaultUseCase(
            engine,
            cache,
            SuggestionsForChat(
                FindSuggestionsUseCase(JetBrainsMarkdownLinkFinder(), JetBrainsMarkdownMentionFinder()),
                FakeVaultSettingsReader(),
                FakeLocalCalendar(),
                clock,
                FakeAppDispatchers(Dispatchers.Unconfined)
            ),
            GhostModelJson()
        ),
        PreviewPlatformConventions.linux,
        CompactChatUseCase(engine),
        runner,
        FakeLocalCalendar(),
        clock,
        history,
        clipboard,
        engine,
        AnswerFromPagesUseCase(engine),
        loopTurn(engine, cache, tools, clipper = clipper, workContext = work),
        TurnRouter(engine, GhostModelJson()),
        preferences,
        FakeReplyLines(),
        sourceSites,
        documentReader,
        VaultGuide(cache)
    )
}
