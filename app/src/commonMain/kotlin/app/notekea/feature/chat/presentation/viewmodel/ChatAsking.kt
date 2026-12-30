package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.sources.FoundSource
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.model.ChatStep

internal class ChatAsking(
    private val host: ChatHost,
    private val keeping: ChatKeeping,
    private val answering: ChatAnswering,
    private val siteSearch: ChatSiteSearch,
    private val attaching: ChatAttaching,
    private val work: ChatTurnWork,
    private val onEnded: (entry: ChatEntry?) -> Unit
) {
    // History turns take the ids below it, however late the read ends.
    private var nextId = ChatKeeping.FIRST_NEW_ID

    private fun newId(): Long = nextId++

    fun send() {
        val current = host.state.value
        if (!current.canSend) return
        host.reduce { it.copy(question = "", pasted = emptyList()) }
        sendAs(current.question.trim(), current.pasted)
    }

    fun askRequest(request: String) {
        val isAsked = host.state.value
            .copy(question = request)
            .canSend
        if (isAsked) ask(request, ChatScope.VAULT, null, null)
    }

    fun askAttached(request: String) {
        if (host.state.value
                .copy(question = request)
                .canSend
        ) {
            sendAs(request)
        }
    }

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
                if (UNFINISHED in request) return host.reduce { it.copy(question = request) }
                askAfter(from, TurnTask(request))
            }
        }
    }

    fun retry(id: Long) {
        val failed = host.state.value.entryOf(id) ?: return

        if (failed.error == ChatError.Clip) return work.track(siteSearch.clip(id))

        host.reduce { current ->
            current.copy(current.entries.filterNot { it.id == id })
        }

        askAfter(failed, failed.task, failed.question, failed.follows, failed.untickedSources)
    }

    private fun sendAs(reply: String, pasted: List<String> = emptyList()) {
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
            TurnTask(reply, attached?.text, pasted = pasted)
        )
    }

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

        host.reduce { it.copy(it.entries + entry, isMemoryUnwritten = false) }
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

    // Kept either way, so the history does not hold a failed turn as still answering.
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
