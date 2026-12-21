package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.Job

/**
 * How [ChatViewModel] starts a turn: what is typed, a reply to a question back, a button's request or a Retry, each
 * a new entry answered by [answering]. [launchTurn] starts its work with the given failure handler, [log] logs one,
 * [onEnded] is told of each turn answered as it ended.
 */
internal class ChatAsking(
    private val host: ChatHost,
    private val keeping: ChatKeeping,
    private val answering: ChatAnswering,
    private val siteSearch: ChatSiteSearch,
    private val attaching: ChatAttaching,
    private val work: ChatTurnWork,
    private val launchTurn: (onError: (Throwable) -> Unit, block: suspend () -> Unit) -> Job,
    private val log: (throwable: Throwable, message: String) -> Unit,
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
        sendAs(reply = current.question.trim())
    }

    fun askRequest(request: String) {
        val isAsked = host.state.value.copy(question = request).canSend
        if (isAsked) ask(message = request, scope = ChatScope.VAULT, scopeName = null, place = null)
    }

    // An action of the file dropped on the chat, sent with it as a typed message would be; what is typed stays.
    fun askAttached(request: String) {
        if (host.state.value.copy(question = request).canSend) sendAs(reply = request)
    }

    /** [request] asked as a turn that follows [from], of what it was asked of; [message] is what it shows. */
    fun askAfter(from: ChatEntry, request: String, message: String = request) {
        // A button of an older turn clicked while one is answering starts no second turn beside it.
        if (host.state.value.isAnswering) return
        askAgainOf(entry = from, task = request, message = message)
    }

    // A clip that reached no page clips its pages again; any other failed turn is asked again in its place.
    fun retry(id: Long) {
        val failed = entryOf(id = id) ?: return

        if (host.state.value.isAnswering) return

        if (failed.error == ChatError.Clip) {
            siteSearch.clip(id = id)?.let { work.track(turn = it) }
            return
        }

        host.reduce { current ->
            current.copy(
                entries = current.entries.filterNot { it.id == id }
            )
        }

        askAgainOf(entry = failed, task = failed.task, message = failed.question)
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
            place = host.activeNote.takeIf { scope != ChatScope.VAULT },
            task = attached?.requestOf(request = reply) ?: reply
        )
    }

    // [task] asked of the note or folder [entry] was asked of, though another note is open now; a turn of an earlier
    // session no longer knows its note, and is asked of the whole vault.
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
        val id = newId()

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

        host.reduce { it.copy(entries = it.entries + entry) }
        keeping.keep()

        val turn = launchTurn({ failed(id = id, throwable = it) }) {
            keeping.compactIfIdle()
            answering.answer(entry = entry, task = task)
            onEnded(entryOf(id = id))
            siteSearch.offer(id = id)
            keeping.save()
        }

        work.track(turn = turn)
    }

    // An unexpected failure is not the model's, which its answer's steps tell. A turn still answering ends failed,
    // with Retry; after it ended, the failure is the work's after it, and the turn stays as it ended. Kept either
    // way, so the history does not hold it as still answering.
    private fun failed(id: Long, throwable: Throwable) {
        val isAnswering = entryOf(id = id)?.isAnswering == true
        val message = if (isAnswering) UNEXPECTED_ERROR_MESSAGE else AFTER_TURN_FAILED_MESSAGE
        log(throwable, message)

        if (isAnswering) {
            host.update(id = id) { it.copy(step = ChatStep.DONE, outcome = TurnOutcome.FAILED) }
        }

        keeping.save()
    }

    private fun entryOf(id: Long): ChatEntry? = host.state.value.entries.firstOrNull { it.id == id }

    companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "The chat failed unexpectedly"

        private const val AFTER_TURN_FAILED_MESSAGE =
            "The chat's work after a turn (offering the sites, writing the history) failed"
    }
}
