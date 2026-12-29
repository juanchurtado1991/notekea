package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.domain.toggled
import kotlinx.coroutines.Job

/**
 * "I do not have it, shall I look for it?": a question the notes do not answer is offered the vault's web source sites;
 * the pages the person ticks are clipped into their section and answer it. Nothing is clipped unasked.
 */
internal class ChatSiteSearch(
    private val vaultPath: String,
    private val answerFromPages: AnswerFromPagesUseCase,
    private val host: ChatHost,
    private val onAnswered: () -> Unit,
    private val sourceSites: SourceSites
) {
    /** What [intent] asks of the search; the work it starts, which Stop and Clear end, when it writes an answer. */
    fun on(intent: ChatIntent.SiteIntent): Job? = when (intent) {
        is ChatIntent.OnSiteSearch -> {
            host.launch { search(intent.id) }
            null
        }

        is ChatIntent.OnSitePageToggle -> {
            toggle(intent)
            null
        }

        is ChatIntent.OnSiteClip -> {
            clip(intent.id)
        }
    }

    /** The ticked pages of turn [id] clipped and the turn answered from them: the work Stop and Clear then end. */
    fun clip(id: Long): Job = host.launch { clipAndAnswer(id) }

    /** Offers the sites to turn [id] when it ended on not found, unless its web was a private person's. */
    suspend fun offer(id: Long) {
        val entry = host.state.value.entryOf(id)
        val isOfferable = entry?.outcome == TurnOutcome.NOT_FOUND && !entry.isPersonWithheld
        if (!isOfferable) return
        val found = sourceSites.sitesOf(vaultPath)
        host.update(id) { it.copy(sites = found) }
    }

    private suspend fun search(id: Long) {
        val entry = host.state.value
            .entryOf(id)
            ?.takeIf { !it.isLookingInSites } ?: return

        host.update(id) { it.copy(isLookingInSites = true) }

        val pages = try {
            sourceSites.pagesFor(
                vaultPath,
                entry.task.request,
                { progress ->
                    host.update(id) { it.copy(progress = progress) }
                }
            )
        } finally {
            host.update(id) { it.copy(isLookingInSites = false, progress = null) }
        }

        host.update(id) { shown ->
            shown.copy(
                sitePages = pages,
                pickedPages = pages.map { it.url }.toSet()
            )
        }
    }

    private fun toggle(intent: ChatIntent.OnSitePageToggle) = host.update(intent.id) {
        it.copy(pickedPages = it.pickedPages.toggled(intent.url))
    }

    /**
     * The ticked pages clipped, and turn [id] answered again from them; not found again when they do not say, and
     * failed, its pages kept for Retry, when none of them could be clipped.
     */
    private suspend fun clipAndAnswer(id: Long) {
        val entry = host.state.value.entryOf(id) ?: return

        val picked = entry.sitePages.orEmpty().filter {
            it.url in entry.pickedPages
        }

        val isReady = picked.isNotEmpty() && !entry.isAnswering
        if (!isReady) return

        host.update(id) {
            it.copy(
                outcome = null,
                error = null,
                step = ChatStep.COMPOSING,
                sitePages = null,
                sites = emptyList(),
                cut = emptyList(),
                // The thumbs were on the answer it had; the new one is not judged yet.
                feedback = null
            )
        }

        // Null while nothing is clipped; the model's failure, if it failed to answer.
        var answer: String? = null
        var failure: ChatError? = null

        try {
            val clipped = sourceSites.clip(
                vaultPath,
                picked,
                { progress ->
                    host.update(id) { it.copy(progress = progress) }
                }
            )

            host.update(id) { it.copy(progress = null, step = ChatStep.WRITING) }

            if (clipped.isNotEmpty()) {
                answer = ""

                answerFromPages(question = entry.task.request, pages = clipped).collect { step ->
                    if (step is AnswerStep.Failed) {
                        failure = step.error
                        // A clip's model failure shows on the model as a turn's does.
                        host.noteFailure(step.error)
                    }

                    if (step is AnswerStep.Cut) host.update(id) { it.after(step) }

                    if (step !is AnswerStep.Writing) return@collect
                    answer = step.text
                    host.update(id) { it.copy(answer = step.text) }
                }
            }
        } finally {
            finish(id, answer, entry.sitePages, failure)
        }

        onAnswered()
    }

    // The turn ends on [answer], while it still answers: a clip answer that was stopped is not written as not found
    // or answered. Stopped before it answered, it keeps its [pages] to clip again, for a Retry.
    private fun finish(
        id: Long,
        answer: String?,
        pages: List<SourcePage>?,
        failure: ChatError?
    ) = host.update(id) {
        when {
            it.isAnswering -> it.endedOn(answer, pages, failure)
            answer == null -> it.copy(sitePages = pages)
            else -> it
        }
    }

    // Nothing clipped (offline, say) is the clip's failure, not the pages' silence: its [pages] come back for Retry to
    // clip again. A model that failed on the answer is its [failure], with Retry.
    private fun ChatEntry.endedOn(
        answer: String?,
        pages: List<SourcePage>?,
        failure: ChatError?
    ): ChatEntry {
        if (failure != null) {
            return ended(TurnOutcome.FAILED).copy(error = failure)
        }

        if (answer == null) {
            return ended(TurnOutcome.FAILED).copy(sitePages = pages, error = ChatError.Clip)
        }

        val isNotFound = AnswerPrompt.isNotFoundReply(answer)

        return ended(if (isNotFound) TurnOutcome.NOT_FOUND else TurnOutcome.ANSWERED).copy(
            answer = if (isNotFound) "" else answer
        )
    }
}
