package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.domain.replies.AnswerHelpUseCase
import app.notekea.chat.domain.replies.ConverseUseCase
import app.notekea.chat.domain.replies.DescribeVaultUseCase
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
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import kotlin.time.Clock

/**
 * The chat of the vault at [vaultPath]: requests worked on by the agent's loop ([RunTurnUseCase]) one at a time, the
 * answer shown as it is written, kept in the vault's history ([historyStore]); the model in use is looked at when the
 * chat shows, so it can offer Settings → AI model instead of a question field that cannot answer.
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
    sources: ChatSources,
    runTurn: RunTurnUseCase,
    router: TurnRouter,
    preferencesStore: AppPreferencesStore,
    documentReader: DocumentReader? = null
) : BaseViewModel<ChatState, ChatIntent, ChatEffect>(initialState = ChatState()) {

    private val host = object :
        ChatHost,
        ViewModelHost<ChatState, ChatEffect> by hostOf(
            onError = {
                logger.e(throwable = it) { UNEXPECTED_ERROR_MESSAGE }
            }
        ) {
        override val notes: Collection<NoteEntry> get() = this@ChatViewModel.notes
        override var charts: Collection<RelativePath> = emptyList()
        override val activeNote: RelativePath? get() = this@ChatViewModel.activeNote
        override val working: WorkContext? get() = state.value.shared

        override fun update(
            id: Long,
            change: (ChatEntry) -> ChatEntry
        ) = this@ChatViewModel.update(id = id, change = change)

        override fun follow(
            id: Long,
            step: AnswerStep
        ) = this@ChatViewModel.follow(id = id, step = step)
    }

    private val replies = ChatReplies(
        vaultPath = vaultPath,
        converse = converse,
        answerHelp = answerHelp,
        describeVault = describeVault,
        shortcuts = HelpShortcuts.of(conventions = conventions),
        todayIn = { actions.todayIn(notes = it) },
        working = { state.value.shared }
    )

    private val actions = ChatActions(
        vaultPath = vaultPath,
        actionRunner = actionRunner,
        localCalendar = localCalendar,
        clock = clock,
        host = host
    )

    private val siteSearch = ChatSiteSearch(
        vaultPath = vaultPath,
        sources = sources,
        host = host,
        onAnswered = { keeping.save() },
        // A clip's model failure shows on the model as a turn's does.
        onModelFailed = { modelCheck.noteOf(error = it) }
    )

    private val attaching = ChatAttaching(
        host = host,
        onAsk = { asking.askAttached(request = it) },
        documentReader = documentReader
    )

    // [asking] is made after the parts it uses: they reach it only once a button is clicked.
    private val offers = ChatOffers(host = host, onAsk = ::askAfter)

    private val remembering = ChatRemembering(
        vaultPath = vaultPath,
        actionRunner = actionRunner,
        today = { actions.today() },
        host = host,
        onAsk = { from, request -> askAfter(from = from, request = request, message = request) }
    )

    private val keeping = ChatKeeping(
        vaultPath = vaultPath,
        historyStore = historyStore,
        memory = ConversationMemory(compactChat = compactChat),
        clock = clock,
        host = host
    )

    private val agent = ChatAgent(
        vaultPath = vaultPath,
        actions = actions,
        host = host,
        runTurn = runTurn,
        router = router,
        preferencesStore = preferencesStore
    )

    private val answering = ChatAnswering(
        keeping = keeping,
        agent = agent,
        replies = replies,
        host = host
    )

    private var notes: Collection<NoteEntry> = emptyList()
    private var activeNote: RelativePath? = null

    private val modelCheck = ChatModelCheck(llmEngine = llmEngine, host = host)

    private val work = ChatTurnWork(host = host, keeping = keeping)

    private val asking: ChatAsking = ChatAsking(
        host = host,
        keeping = keeping,
        answering = answering,
        siteSearch = siteSearch,
        attaching = attaching,
        work = work,
        launchTurn = { onError, block -> launchGuarded(onError = onError, block = block) },
        log = { throwable, message ->
            logger.e(throwable = throwable) { message }
        },
        onEnded = { modelCheck.noteEnded(error = it?.error) }
    )

    init {
        launchLogged(message = UNEXPECTED_ERROR_MESSAGE) {
            val entries = keeping.load { asking.newId() }
            reduce { it.copy(entries = entries + it.entries) }
        }

        checkModel()
    }

    override fun handleIntent(intent: ChatIntent) {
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
                emit(effect = SourceShown.of(source = intent.source))
            }

            is ChatIntent.OnRetry -> {
                asking.retry(id = intent.id)
            }

            ChatIntent.OnClearHistory -> {
                clear()
            }

            ChatIntent.OnCopyChat -> {
                clipboard.copy(text = ChatTranscript.of(state = state.value))
            }

            ChatIntent.OnCompact -> {
                keeping.remember(isAsked = true)
            }

            ChatIntent.OnModelSettingsOpen -> {
                emit(effect = ChatEffect.OpenModelSettings)
            }

            ChatIntent.OnShown, ChatIntent.OnModelChange -> {
                checkModel()
            }

            is ChatIntent.OnNotesChange -> {
                notes = actions.holding(notes = intent.notes, folders = intent.folders)
                host.charts = intent.charts
            }

            is ChatIntent.OnActionPlace -> {
                actions.place(intent = intent)
            }

            is ChatIntent.OnActionStepToggle -> {
                actions.toggle(intent = intent)
            }

            is ChatIntent.OnIndexChange -> {
                reduce { it.copy(isIndexReady = intent.isReady) }
            }

            is ChatIntent.OnActiveNoteChange -> {
                changeActiveNote(path = intent.path)
            }

            is ChatIntent.OnWorkChange, is ChatIntent.OnWorkRemove, ChatIntent.OnWorkShare -> {
                reduce { it.working(intent = intent) }
            }

            else -> {
                handleActionIntent(intent = intent)
            }
        }
    }

    // The intents of proposed actions, found notes, follow-ups, the memory and site search: the rest of
    // [handleIntent].
    private fun handleActionIntent(intent: ChatIntent) {
        // A button under an answer asks nothing while a turn answers ([ChatIntent.AnswerButton]).
        if (intent is ChatIntent.AnswerButton && state.value.isAnswering) return

        when (intent) {
            is ChatIntent.OnActionConfirm -> {
                changeKept(id = intent.id) { actions.confirm(entry = it, notes = notes) }
            }

            is ChatIntent.OnActionCancel -> {
                entryOf(id = intent.id)?.let { actions.cancel(entry = it) }
            }

            is ChatIntent.OnActionUndo -> {
                changeKept(id = intent.id) { actions.undo(entry = it) }
            }

            is ChatIntent.OnFoundClick -> {
                emit(effect = foundEffectOf(row = intent.row))
            }

            is ChatIntent.OnSectionChoose -> {
                offers.chooseSection(intent = intent)
            }

            is ChatIntent.OnFollowUp -> {
                offers.followUp(id = intent.id, text = intent.text)
            }

            is ChatIntent.OnWebSave -> {
                offers.followUp(id = intent.id, text = intent.request)
                val closed = ChatIntent.OnWebSaveClose(id = intent.id)
                EntryFeedback.on(intent = closed, update = ::update, keep = keeping::keep)
            }

            is ChatIntent.OnRequest -> {
                asking.askRequest(request = intent.text)
            }

            is ChatIntent.AttachIntent -> {
                attaching.on(intent = intent)
            }

            is ChatIntent.MemoryIntent -> {
                remembering.on(intent = intent)
            }

            is ChatIntent.OnSiteSearch,
            is ChatIntent.OnSitePageToggle,
            is ChatIntent.OnSiteClip -> {
                siteSearch.on(intent = intent)?.let { work.track(turn = it) }
            }

            is ChatIntent.OnOfferedClick -> {
                entryOf(id = intent.id)?.let { offers.offeredBy(entry = it) }
            }

            is ChatIntent.OnAnswerSave -> {
                entryOf(id = intent.id)?.let {
                    val request = SavedAnswer.requestOf(request = intent.request, entry = it)
                    asking.askAfter(from = it, request = request, message = intent.request)
                }
            }

            else -> {
                EntryFeedback.on(intent = intent, update = ::update, keep = keeping::keep)
            }
        }
    }

    private fun askAfter(from: ChatEntry, request: String, message: String) =
        asking.askAfter(from = from, request = request, message = message)

    private fun changeKept(id: Long, change: suspend (ChatEntry) -> Unit) {
        val entry = entryOf(id = id) ?: return

        launchLogged(message = UNEXPECTED_ERROR_MESSAGE) {
            change(entry)
            keeping.save()
        }
    }

    private fun entryOf(id: Long): ChatEntry? = state.value.entries.firstOrNull { it.id == id }

    override fun onCleared() {
        work.endAll()
        super.onCleared()
    }

    // The turn is written to the history once, when its work ends.
    private fun follow(id: Long, step: AnswerStep) {
        update(id = id) { it.after(step = step) }
        if (step is AnswerStep.Failed) modelCheck.noteOf(error = step.error)
    }

    private fun clear() {
        work.endAll()
        keeping.clear()
        reduce { it.copy(entries = emptyList(), contextUsage = 0f) }
    }

    private fun checkModel() {
        launchLogged(message = UNEXPECTED_ERROR_MESSAGE) { modelCheck.check() }
    }

    private fun changeActiveNote(path: RelativePath?) {
        activeNote = path

        reduce {
            it.copy(
                noteName = path?.nameWithoutExtension,
                folderName = path?.parent?.takeUnless { folder -> folder.isRoot }?.name
            )
        }
    }

    private fun update(id: Long, change: (ChatEntry) -> ChatEntry) {
        reduce { it.withEntry(id = id, change = change) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = ChatAsking.UNEXPECTED_ERROR_MESSAGE
    }
}
