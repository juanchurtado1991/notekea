package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.answer.ConverseUseCase
import app.notekea.chat.domain.answer.DescribeVaultUseCase
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.domain.help.AnswerHelpUseCase
import app.notekea.chat.domain.loop.ChatLoop
import app.notekea.chat.domain.plan.ActionRunner
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.model.stopped
import app.notekea.chat.presentation.model.working
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import kotlinx.coroutines.Job
import kotlin.time.Clock

/**
 * The chat of the vault at [vaultPath]: requests worked on by the agent's loop ([ChatLoop]) one at a time, the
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
    loop: ChatLoop,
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
        onAnswered = { keeping.save() }
    )

    private val attaching = ChatAttaching(
        host = host,
        onAsk = ::askAttached,
        documentReader = documentReader
    )

    private val offers = ChatOffers(host = host, onAsk = ::askAfter)

    private val remembering = ChatRemembering(
        vaultPath = vaultPath,
        actionRunner = actionRunner,
        today = { actions.today() },
        host = host,
        onAsk = ::askAfter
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
        loop = loop
    )

    private val answering = ChatAnswering(
        keeping = keeping,
        agent = agent,
        replies = replies,
        host = host
    )

    private var notes: Collection<NoteEntry> = emptyList()
    private var activeNote: RelativePath? = null
    private var nextId = 0L

    // The work of the turns, answers and clips alike, which Stop and Clear end: a clip of an older turn runs beside
    // a new question (the code review of 2026-12-01).
    private val modelCheck = ChatModelCheck(llmEngine = llmEngine, host = host)

    private val turns = mutableListOf<Job>()

    init {
        launchLogged(message = UNEXPECTED_ERROR_MESSAGE) {
            val entries = keeping.load {
                nextId++
            }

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
                send()
            }

            ChatIntent.OnStop -> {
                stop()
            }

            is ChatIntent.OnScopeSelect -> {
                reduce { it.copy(scope = intent.scope) }
            }

            is ChatIntent.OnSourceClick -> {
                emit(effect = SourceShown.of(source = intent.source))
            }

            is ChatIntent.OnRetry -> {
                retry(id = intent.id)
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
        // Clicked while a turn answers, the button asked nothing: a save offer closed then was kept closed, and a
        // choice's Remember kept, for a request never asked (the review of 2026-12-19, P4).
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

            // Under an answer: the follow-ups, the answers to choose of a question back and the web's search,
            // answered as following that entry, an older one too (the review of 2026-12-19, P3).
            is ChatIntent.OnFollowUp -> {
                followUp(id = intent.id, text = intent.text)
            }

            is ChatIntent.OnWebSave -> {
                followUp(id = intent.id, text = intent.request)
                val closed = ChatIntent.OnWebSaveClose(id = intent.id)
                EntryFeedback.on(intent = closed, update = ::update, keep = keeping::keep)
            }

            is ChatIntent.OnRequest -> {
                askRequest(request = intent.text)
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
                siteSearch.on(intent = intent)?.let { track(turn = it) }
            }

            is ChatIntent.OnOfferedClick -> {
                entryOf(id = intent.id)?.let { offers.offeredBy(entry = it) }
            }

            is ChatIntent.OnAnswerSave -> {
                entryOf(id = intent.id)?.let {
                    val request = SavedAnswer.requestOf(request = intent.request, entry = it)
                    askAfter(from = it, request = request, message = intent.request)
                }
            }

            else -> {
                EntryFeedback.on(intent = intent, update = ::update, keep = keeping::keep)
            }
        }
    }

    private fun askRequest(request: String) {
        val isAsked = state.value.copy(question = request).canSend
        if (isAsked) ask(message = request, scope = ChatScope.VAULT, scopeName = null, place = null)
    }

    // An action of the file dropped on the chat, sent with it as a typed message would be; what is typed stays.
    private fun askAttached(request: String) {
        if (state.value.copy(question = request).canSend) sendAs(reply = request)
    }

    /** [text] asked as a turn that follows entry [id], of what it was asked of. */
    private fun followUp(id: Long, text: String) {
        val from = entryOf(id = id) ?: return
        askAfter(from = from, request = from.taskAnswered(reply = text), message = text)
    }

    /** [request] asked as a turn that follows [from], of what it was asked of; [message] is what it shows. */
    private fun askAfter(from: ChatEntry, request: String, message: String = request) {
        // A button of an older turn clicked while one is answering starts no second turn beside it.
        if (state.value.isAnswering) return
        askAgainOf(entry = from, task = request, message = message)
    }

    private fun changeKept(id: Long, change: suspend (ChatEntry) -> Unit) {
        val entry = entryOf(id = id) ?: return

        launchLogged(message = UNEXPECTED_ERROR_MESSAGE) {
            change(entry)
            keeping.save()
        }
    }

    private fun entryOf(id: Long): ChatEntry? = state.value.entries.firstOrNull { it.id == id }

    override fun onCleared() {
        endTurns()
        super.onCleared()
    }

    private fun send() {
        val current = state.value
        if (!current.canSend) return
        reduce { it.copy(question = "") }
        sendAs(reply = current.question.trim())
    }

    // [reply] goes with the file dropped on the chat under its text, the file then taken off; with no file, a reply
    // after a question back answers it: the loop works on the request with the answer.
    private fun sendAs(reply: String) {
        val current = state.value
        val attached = current.attached
        val last = current.entries.lastOrNull()

        val askedBack = last?.takeIf { entry ->
            attached == null && entry.askedBack != null
        }

        attaching.taken()

        if (askedBack != null) {
            return askAgainOf(
                entry = askedBack,
                task = askedBack.taskAnswered(reply = reply),
                message = reply
            )
        }

        val scope = current.askedScope()

        ask(
            message = reply,
            scope = scope,
            scopeName = current.nameOf(scope = scope),
            place = activeNote.takeIf { scope != ChatScope.VAULT },
            task = attached?.requestOf(request = reply) ?: reply
        )
    }

    // A clip that reached no page clips its pages again; any other failed turn is asked again in its place.
    private fun retry(id: Long) {
        val failed = entryOf(id = id) ?: return

        if (state.value.isAnswering) return

        if (failed.error == ChatError.Clip) {
            siteSearch.clip(id = id)?.let { track(turn = it) }
            return
        }

        reduce { current ->
            current.copy(
                entries = current.entries.filterNot { it.id == id }
            )
        }

        askAgainOf(entry = failed, task = failed.task, message = failed.question)
    }

    // [task] asked of the note or folder [entry] was asked of, though another note is open now (the code review of
    // 2026-12-01); a turn of an earlier session no longer knows its note, and is asked of the whole vault.
    private fun askAgainOf(entry: ChatEntry, task: String, message: String = task) {
        val isPlaceKnown = entry.scope == ChatScope.VAULT || entry.place != null

        ask(
            message = message,
            scope = if (isPlaceKnown) entry.scope else ChatScope.VAULT,
            scopeName = entry.scopeName.takeIf { isPlaceKnown },
            place = entry.place,
            task = task
        )
    }

    // [message] is what the person said, [task] what the loop works on: the same, unless a button words it.
    private fun ask(
        message: String,
        scope: ChatScope,
        scopeName: String?,
        place: RelativePath?,
        task: String = message
    ) {
        val id = nextId++

        val entry = ChatEntry(
            id = id,
            question = message,
            scope = scope,
            step = ChatStep.PLANNING,
            answer = "",
            sources = emptyList(),
            scopeName = scopeName,
            outcome = null,
            error = null,
            place = place,
            language = keeping.languageOf(message = message, id = id),
            task = task
        )

        reduce { it.copy(entries = it.entries + entry) }
        keeping.keep()

        val turn = launchGuarded(onError = { failed(id = id, throwable = it) }) {
            keeping.compactIfIdle()
            answering.answer(entry = entry, task = task)
            siteSearch.offer(id = id)
            keeping.save()
        }

        track(turn = turn)
    }

    private fun track(turn: Job) {
        turns.removeAll { it.isCompleted }
        turns += turn
    }

    private fun endTurns() {
        turns.forEach { it.cancel() }
        turns.clear()
    }

    // The turn is written to the history once, when its work ends.
    private fun follow(id: Long, step: AnswerStep) {
        update(id = id) { it.after(step = step) }
        if (step is AnswerStep.Failed) modelCheck.noteOf(error = step.error)
    }

    /** Stops the answers being written; their text so far stays, with the citations they already hold. */
    private fun stop() {
        val answering = state.value.entries.filter { it.isAnswering }
        if (answering.isEmpty()) return
        endTurns()

        answering.forEach { entry ->
            update(id = entry.id) { it.stopped() }
        }

        keeping.save()
    }

    private fun clear() {
        endTurns()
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

    // An unexpected failure is not the model's, which its answer's steps tell (the code review of 2026-12-01: any
    // failure hid the chat as a failed model). A turn still answering ends failed, with Retry; after it ended, the
    // failure is the work's after it, and the turn stays as it ended.
    private fun failed(id: Long, throwable: Throwable) {
        val isAnswering = entryOf(id = id)?.isAnswering == true
        val message = if (isAnswering) UNEXPECTED_ERROR_MESSAGE else AFTER_TURN_FAILED_MESSAGE
        logger.e(throwable = throwable) { message }
        if (isAnswering) update(id = id) { it.copy(step = ChatStep.DONE, outcome = TurnOutcome.FAILED) }

        // Failed after its work too, the turn is kept as it ended: the history held it as still answering (the
        // review of 2026-12-19, P6).
        keeping.save()
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "The chat failed unexpectedly"

        const val AFTER_TURN_FAILED_MESSAGE =
            "The chat's work after a turn (offering the sites, writing the history) failed"
    }
}
