package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.notes.domain.RelativePath

/**
 * How [ChatViewModel] starts a turn: what is typed, a reply to a question back, a button's request or a Retry, each
 * a new entry answered by [answering]. [onEnded] is told of each turn answered as it ended.
 */
internal class ChatAsking(
    private val host: ChatHost,
    private val keeping: ChatKeeping,
    private val answering: ChatAnswering,
    private val siteSearch: ChatSiteSearch,
    private val attaching: ChatAttaching,
    private val work: ChatTurnWork,
    private val onEnded: (entry: ChatEntry?) -> Unit
) {
    // The turns read from the history take the ids below it ([ChatKeeping.load]), however late the read ends.
    private var nextId = ChatKeeping.FIRST_NEW_ID

    // The id of the next turn's entry.
    private fun newId(): Long = nextId++

    fun send() {
        val current = host.state.value
        if (!current.canSend) return
        host.reduce { it.copy(question = "") }
        sendAs(current.question.trim())
    }

    fun askRequest(request: String) {
        val isAsked = host.state.value
            .copy(question = request)
            .canSend
        if (isAsked) ask(request, ChatScope.VAULT, null, null)
    }

    // An action of the file dropped on the chat, sent with it as a typed message would be; what is typed stays.
    fun askAttached(request: String) {
        if (host.state.value
                .copy(question = request)
                .canSend
        ) {
            sendAs(request)
        }
    }

    /** What a button under an answer asks: the person's words, or the button's, stay the message shown. */
    fun follow(intent: ChatIntent.FollowIntent) {
        val from = host.state.value.entryOf(intent.id) ?: return

        when (intent) {
            is ChatIntent.OnFollowUp -> {
                askAfter(from, from.taskAnswered(intent.text), intent.text)
            }

            is ChatIntent.OnWebSearch -> {
                askAfter(from, from.task.searched(), intent.request)
            }

            is ChatIntent.OnWebSave -> {
                host.update(from.id) { it.copy(isSaveOffered = false) }
                askAfter(from, from.taskAnswered(intent.request), intent.request)
            }

            is ChatIntent.OnAnswerSave -> {
                val vault = host.notes.map { it.file.path }
                askAfter(from, SavedAnswer.requestOf(intent.request, from, vault), intent.request)
            }

            is ChatIntent.OnSectionChoose -> {
                val section = from.sectionAsked ?: return
                val request = SectionRequest.of(section, intent.isWhole, intent.isEvery, intent.depth)
                askAfter(from, request, from.question)
            }

            is ChatIntent.OnOfferedClick -> {
                val request = from.offered ?: return
                // Left in the field for the person to finish its "…".
                if (UNFINISHED in request) return host.reduce { it.copy(question = request) }
                askAfter(from, TurnTask(request))
            }
        }
    }

    // A clip that reached no page clips its pages again; any other failed turn is asked again in its place.
    fun retry(id: Long) {
        val failed = host.state.value.entryOf(id) ?: return

        if (failed.error == ChatError.Clip) return work.track(siteSearch.clip(id))

        host.reduce { current ->
            current.copy(
                current.entries.filterNot { it.id == id }
            )
        }

        askAfter(failed, failed.task, failed.question, failed.follows, failed.untickedSources)
    }

    // [reply] goes with the file dropped on the chat under its text, the file then taken off; with no file, a reply
    // after a question back answers it: the loop works on the request with the answer.
    private fun sendAs(reply: String) {
        val current = host.state.value
        val attached = current.attached
        val last = current.entries.lastOrNull()

        val askedBack = last?.takeIf { entry ->
            attached == null && entry.askedBack != null
        }

        attaching.taken()

        if (askedBack != null) {
            return askAfter(
                askedBack,
                askedBack.taskAnswered(reply),
                reply
            )
        }

        val scope = current.askedScope()

        ask(
            reply,
            scope,
            current.nameOf(scope),
            host.activeNote.takeIf { scope != ChatScope.VAULT },
            TurnTask(reply, attached?.text)
        )
    }

    /**
     * [task] asked of the note or folder [from] was asked of, though another note is open now; a turn of an earlier
     * session no longer knows its note, and is asked of the whole vault. [message] is what it shows, [unticked] the
     * sources left when it reads those ticked.
     */
    fun askAfter(
        from: ChatEntry,
        task: TurnTask,
        message: String = task.text,
        follows: Long? = null,
        unticked: List<FoundSource> = emptyList()
    ) {
        val isPlaceKnown = from.scope == ChatScope.VAULT || from.place != null

        ask(
            message,
            if (isPlaceKnown) from.scope else ChatScope.VAULT,
            from.scopeName.takeIf { isPlaceKnown },
            from.place,
            task,
            follows,
            unticked
        )
    }

    // [message] is what the person said, [task] what the loop works on: the same, unless a button words it.
    private fun ask(
        message: String,
        scope: ChatScope,
        scopeName: String?,
        place: RelativePath?,
        task: TurnTask = TurnTask(message),
        follows: Long? = null,
        unticked: List<FoundSource> = emptyList()
    ) {
        val id = newId()

        val entry = ChatEntry(
            id,
            message,
            scope,
            ChatStep.PLANNING,
            "",
            emptyList(),
            scopeName,
            null,
            null,
            place = place,
            language = keeping.languageOf(message, id),
            task = task,
            follows = follows,
            untickedSources = unticked
        )

        host.reduce { it.copy(it.entries + entry) }
        keeping.keep()

        val turn = host.launch({ failed(id, it) }) {
            keeping.compactIfIdle()
            answering.answer(entry, task)
            onEnded(host.state.value.entryOf(id))
            siteSearch.offer(id)
            keeping.save()
        }

        work.track(turn)
    }

    // An unexpected failure is not the model's, which its answer's steps tell. A turn still answering ends failed,
    // with Retry; after it ended, the failure is the work's after it, and the turn stays as it ended. Kept either
    // way, so the history does not hold it as still answering.
    private fun failed(id: Long, throwable: Throwable) {
        val isAnswering = host.state.value
            .entryOf(id = id)
            ?.isAnswering == true
        val message = if (isAnswering) UNEXPECTED_ERROR_MESSAGE else AFTER_TURN_FAILED_MESSAGE
        host.logger.e(throwable) { message }

        if (isAnswering) {
            host.update(id) { it.ended(TurnOutcome.FAILED) }
        }

        keeping.save()
    }

    companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "The chat failed unexpectedly"

        private const val UNFINISHED = "…"

        private const val AFTER_TURN_FAILED_MESSAGE =
            "The chat's work after a turn (offering the sites, writing the history) failed"
    }
}
