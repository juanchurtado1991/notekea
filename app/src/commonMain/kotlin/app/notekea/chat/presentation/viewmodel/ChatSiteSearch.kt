package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatStep
import kotlinx.coroutines.Job

/**
 * "I do not have it, shall I look for it?" (the developer's request of 2026-11-13): a question the notes do not
 * answer is offered the sites of the vault's web sources; their pages closest to it are listed, and the ones the
 * person ticks are clipped into their section and the question answered from them. Nothing is clipped unasked.
 */
internal class ChatSiteSearch(
    private val vaultPath: String,
    sources: ChatSources,
    private val host: ChatHost,
    private val onAnswered: suspend () -> Unit,
    private val onModelFailed: (ChatError) -> Unit
) {
    private val answerFromPages = sources.answerFromPages
    private val sourceSites = sources.sourceSites

    /** What [intent] asks of the search; the work it starts, which Stop and Clear end, when it writes an answer. */
    fun on(intent: ChatIntent): Job? = when (intent) {
        is ChatIntent.OnSiteSearch -> {
            host.launch { search(id = intent.id) }
            null
        }

        is ChatIntent.OnSitePageToggle -> {
            toggle(intent = intent)
            null
        }

        is ChatIntent.OnSiteClip -> {
            clip(id = intent.id)
        }

        else -> {
            null
        }
    }

    /**
     * The ticked pages of turn [id] clipped and the turn answered from them: the work Stop and Clear then end. None
     * while a turn answers (the code review of 2026-11-22: both ran, and Stop ended the wrong one).
     */
    fun clip(id: Long): Job? = if (host.state.value.isAnswering) {
        null
    } else {
        host.launch { clipAndAnswer(id = id) }
    }

    /** Offers the sites to turn [id] when it ended on not found, unless its web was a private person's. */
    suspend fun offer(id: Long) {
        val sites = sourceSites ?: return
        val entry = entryOf(id = id)
        val isOfferable = entry?.outcome == TurnOutcome.NOT_FOUND && !entry.isPersonWithheld
        if (!isOfferable) return
        val found = sites.sitesOf(vaultPath = vaultPath)
        host.update(id) { it.copy(sites = found) }
    }

    private suspend fun search(id: Long) {
        val sites = sourceSites ?: return

        val entry = entryOf(id = id)?.takeIf { !it.isLookingInSites } ?: return

        host.update(id) { it.copy(isLookingInSites = true) }

        val pages = try {
            sites.pagesFor(
                vaultPath = vaultPath,
                question = entry.question,
                onProgress = { progress ->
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
        val url = intent.url
        val picked = if (url in it.pickedPages) it.pickedPages - url else it.pickedPages + url
        it.copy(pickedPages = picked)
    }

    /**
     * The ticked pages clipped, and turn [id] answered again from them; not found again when they do not say, and
     * failed, its pages kept for Retry, when none of them could be clipped.
     */
    private suspend fun clipAndAnswer(id: Long) {
        val sites = sourceSites ?: return
        val entry = entryOf(id = id) ?: return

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
                // The thumbs were on the answer it had; the new one is not judged yet.
                feedback = null
            )
        }

        // Null while nothing is clipped; the model's failure, if it failed to answer.
        var answer: String? = null
        var failure: ChatError? = null

        try {
            val clipped = sites.clip(
                vaultPath = vaultPath,
                pages = picked,
                onProgress = { progress ->
                    host.update(id) { it.copy(progress = progress) }
                }
            )

            host.update(id) { it.copy(progress = null, step = ChatStep.WRITING) }

            if (clipped.isNotEmpty()) {
                answer = ""

                answerFromPages(question = entry.question, pages = clipped).collect { step ->
                    if (step is AnswerStep.Failed) {
                        failure = step.error
                        onModelFailed(step.error)
                    }

                    if (step !is AnswerStep.Writing) return@collect
                    answer = step.text
                    host.update(id) { it.copy(answer = step.text) }
                }
            }
        } finally {
            ended(id = id, answer = answer, pages = entry.sitePages, failure = failure)
        }

        onAnswered()
    }

    // The turn ends on [answer], while it still answers. The code review of 2026-11-22: a clip answer
    // that was stopped was written here as not found or answered, when its work was cancelled. Stopped before it
    // answered, it keeps its [pages] to clip again: they were lost, with no Retry (the review of 2026-12-19, P5).
    private fun ended(
        id: Long,
        answer: String?,
        pages: List<SourcePage>?,
        failure: ChatError?
    ) = host.update(id) {
        when {
            it.isAnswering -> it.endedOn(answer = answer, pages = pages, failure = failure)
            answer == null -> it.copy(sitePages = pages)
            else -> it
        }
    }

    // Nothing clipped is the clip's failure, not the pages' silence (the code review of 2026-12-01: offline, it
    // said not found, with no error and no retry): its [pages] come back for Retry to clip again. A model that failed
    // on the answer is its [failure], with Retry.
    private fun ChatEntry.endedOn(
        answer: String?,
        pages: List<SourcePage>?,
        failure: ChatError?
    ): ChatEntry {
        if (failure != null) {
            return copy(
                step = ChatStep.DONE,
                progress = null,
                outcome = TurnOutcome.FAILED,
                error = failure
            )
        }

        if (answer == null) {
            return copy(
                step = ChatStep.DONE,
                progress = null,
                sitePages = pages,
                outcome = TurnOutcome.FAILED,
                error = ChatError.Clip
            )
        }

        val isNotFound = AnswerPrompt.isNotFoundReply(text = answer)

        return copy(
            step = ChatStep.DONE,
            progress = null,
            answer = if (isNotFound) "" else answer,
            outcome = if (isNotFound) TurnOutcome.NOT_FOUND else TurnOutcome.ANSWERED
        )
    }

    private fun entryOf(id: Long): ChatEntry? = host.state.value.entries.firstOrNull { it.id == id }
}
