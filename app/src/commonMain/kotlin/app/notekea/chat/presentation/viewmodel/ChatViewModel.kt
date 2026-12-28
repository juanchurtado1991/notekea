package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.NewNotePlace
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.domain.replies.AnswerHelpUseCase
import app.notekea.chat.domain.replies.ConverseUseCase
import app.notekea.chat.domain.replies.DescribeVaultUseCase
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.turn.RunTurnUseCase
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.model.working
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.presentation.BaseViewModel
import kotlin.time.Clock
import kotlinx.coroutines.CompletableDeferred

/**
 * The chat of the vault at [vaultPath]: requests worked on one at a time by the agent's loop ([RunTurnUseCase]), kept
 * in the vault's history ([historyStore]); without a usable model it offers Settings → AI model.
 */
class ChatViewModel(
    private val vaultPath: String,
    converse: ConverseUseCase,
    answerHelp: AnswerHelpUseCase,
    describeVault: DescribeVaultUseCase,
    conventions: PlatformConventions,
    compactChat: CompactChatUseCase,
    actionRunner: ActionRunner,
    localCalendar: LocalCalendar,
    private val clock: Clock,
    private val historyStore: ChatHistoryStore,
    private val clipboard: TextClipboard,
    private val llmEngine: LlmEngine,
    answerFromPages: AnswerFromPagesUseCase,
    runTurn: RunTurnUseCase,
    router: TurnRouter,
    preferencesStore: AppPreferencesStore,
    replyLines: ReplyLines,
    sourceSites: SourceSites,
    documentReader: DocumentReader,
    vaultGuide: VaultGuide
) : BaseViewModel<ChatState, ChatIntent, ChatEffect>(ChatState()) {

    private val host = ChatHost(
        hostOf { logger.e(it) { UNEXPECTED_ERROR_MESSAGE } },
        logger
    )

    private val modelCheck = ChatModelCheck(llmEngine, host)

    private val keeping = ChatKeeping(
        vaultPath,
        historyStore,
        ConversationMemory(compactChat),
        clock,
        host
    )

    private val context = ChatContext(localCalendar, clock, host)
    private val actions = ChatActions(vaultPath, actionRunner, host)
    private val transcript = ChatTranscript(replyLines)
    private val work = ChatTurnWork(host, keeping)

    private val siteSearch = ChatSiteSearch(
        vaultPath,
        answerFromPages,
        host,
        keeping::save,
        sourceSites
    )

    private val answering = ChatAnswering(
        keeping,
        ChatAgent(
            vaultPath,
            context,
            actions,
            host,
            runTurn,
            preferencesStore,
            vaultGuide,
            replyLines
        ),
        router,
        ChatReplies(
            vaultPath,
            converse,
            answerHelp,
            describeVault,
            HelpShortcuts.of(conventions),
            context,
            host
        ),
        host
    )

    // Asks through [asking], which in turn takes its file: reached only once a button is clicked.
    private val attaching = ChatAttaching(
        host,
        { asking.askAttached(it) },
        documentReader
    )

    private val asking: ChatAsking = ChatAsking(
        host,
        keeping,
        answering,
        siteSearch,
        attaching,
        work,
        { modelCheck.noteEnded(it?.error) }
    )

    private val remembering = ChatRemembering(
        vaultPath,
        actionRunner,
        context,
        host,
        asking
    )

    init {
        launchLogged(UNEXPECTED_ERROR_MESSAGE) {
            val entries = keeping.load()
            reduce { it.copy(entries + it.entries) }
        }

        checkModel()
    }

    override fun handleIntent(intent: ChatIntent) {
        if (intent is ChatIntent.AnswerButton && state.value.isAnswering) return

        when (intent) {
            is ChatIntent.OnQuestionChange -> {
                reduce { it.copy(question = intent.text) }
            }

            ChatIntent.OnSend -> {
                asking.send()
            }

            ChatIntent.OnStop -> {
                work.stop()
            }

            is ChatIntent.OnScopeSelect -> {
                reduce { it.copy(scope = intent.scope) }
            }

            is ChatIntent.OnSourceClick -> {
                emit(SourceShown.of(intent.source))
            }

            is ChatIntent.OnFoundClick -> {
                emit(foundEffectOf(intent.row))
            }

            is ChatIntent.OnRetry -> {
                asking.retry(intent.id)
            }

            is ChatIntent.OnRequest -> {
                asking.askRequest(intent.text)
            }

            is ChatIntent.FollowIntent -> {
                asking.follow(intent)
            }

            is ChatIntent.FeedbackIntent -> {
                EntryFeedback.on(intent, host::update, keeping::keep)
            }

            is ChatIntent.CardIntent -> {
                handleCard(intent)
            }

            is ChatIntent.AttachIntent -> {
                attaching.on(intent)
            }

            is ChatIntent.MemoryIntent -> {
                remembering.on(intent)
            }

            is ChatIntent.SiteIntent -> {
                siteSearch.on(intent)?.let { work.track(it) }
            }

            is ChatIntent.WorkIntent -> {
                reduce { it.working(intent) }
            }

            ChatIntent.OnClearHistory -> {
                clear()
            }

            ChatIntent.OnCopyChat -> {
                val shown = state.value
                launchLogged(UNEXPECTED_ERROR_MESSAGE) { clipboard.copy(transcript.of(shown)) }
            }

            ChatIntent.OnCompact -> {
                keeping.remember(true)
            }

            ChatIntent.OnModelSettingsOpen -> {
                emit(ChatEffect.OpenModelSettings)
            }

            ChatIntent.OnShown, ChatIntent.OnModelChange -> {
                checkModel()
            }

            is ChatIntent.OnFlushRequest -> {
                flush(intent.done)
            }

            is ChatIntent.OnNotesChange -> {
                host.notes = intent.notes
                reduce { it.copy(folders = NewNotePlace.foldersOf(intent.notes, intent.folders)) }
                host.charts = intent.charts
            }

            is ChatIntent.OnIndexChange -> {
                reduce { it.copy(isIndexReady = intent.isReady) }
            }

            is ChatIntent.OnActiveNoteChange -> {
                changeActiveNote(intent.path)
            }
        }
    }

    private fun handleCard(intent: ChatIntent.CardIntent) {
        when (intent) {
            is ChatIntent.OnActionConfirm -> {
                changeKept(intent.id) { actions.confirm(it) }
            }

            is ChatIntent.OnActionDayChoose -> {
                changeKept(intent.id) { actions.confirmOnDay(it, intent.note) }
            }

            is ChatIntent.OnActionPlace -> {
                actions.place(intent)
            }

            is ChatIntent.OnActionStepToggle -> {
                actions.toggle(intent)
            }

            is ChatIntent.OnActionCancel -> {
                state.value.entryOf(intent.id)?.let { actions.cancel(it) }
            }

            is ChatIntent.OnActionUndo -> {
                changeKept(intent.id) { actions.undo(it) }
            }
        }
    }

    private fun changeKept(id: Long, change: suspend (ChatEntry) -> Unit) {
        val entry = state.value.entryOf(id) ?: return

        launchLogged(UNEXPECTED_ERROR_MESSAGE) {
            host.changing {
                change(entry)
                keeping.save()
            }
        }
    }

    // The changes under way and what the history says of them: the vault closes after both.
    private fun flush(done: CompletableDeferred<Unit>) {
        launchLogged(UNEXPECTED_ERROR_MESSAGE) {
            host.changesEnded()
            keeping.written()
            done.complete(Unit)
        }
    }

    override fun onCleared() {
        work.endAll()
        super.onCleared()
    }

    private fun clear() {
        work.endAll()
        keeping.clear()
        reduce { it.copy(emptyList(), contextUsage = 0f) }
    }

    private fun checkModel() {
        launchLogged(UNEXPECTED_ERROR_MESSAGE) { modelCheck.check() }
    }

    private fun changeActiveNote(path: RelativePath?) {
        host.activeNote = path

        reduce {
            it.copy(
                noteName = path?.nameWithoutExtension,
                folderName = path?.parent?.takeUnless { folder -> folder.isRoot }?.name
            )
        }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = ChatAsking.UNEXPECTED_ERROR_MESSAGE
    }
}
