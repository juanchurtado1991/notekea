package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.toggled
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.feature.chat.domain.sources.SourcePage
import app.notekea.feature.chat.domain.sources.SourceSites
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.model.ChatStep
import kotlinx.coroutines.Job

internal class ChatSiteSearch(
    private val vaultPath: String,
    private val answerFromPages: AnswerFromPagesUseCase,
    private val host: ChatHost,
    private val onAnswered: () -> Unit,
    private val sourceSites: SourceSites
) {
    private val searches = mutableMapOf<Long, Job>()

    /** The clip begun, if any: it is of its turn, while a search ends by its own Stop. */
    fun on(intent: ChatIntent.SiteIntent): Job? = when (intent) {
        is ChatIntent.OnSiteSearch -> {
            search(intent.id)
            null
        }

        is ChatIntent.OnSiteSearchStop -> {
            searches[intent.id]?.cancel()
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

    fun clip(id: Long): Job = host.launch { clipAndAnswer(id) }

    suspend fun offer(id: Long) {
        val entry = host.state.value.entryOf(id)
        val isOfferable = entry?.outcome == TurnOutcome.NOT_FOUND && !entry.isPersonWithheld
        if (!isOfferable) return
        val found = sourceSites.sitesOf(vaultPath)
        host.update(id) { it.copy(sites = found) }
    }

    fun endSearches() = searches.values.toList().forEach { it.cancel() }

    private fun search(id: Long) {
        val entry = host.state.value
            .entryOf(id)
            ?.takeIf { !it.isLookingInSites } ?: return

        host.update(id) { it.copy(isLookingInSites = true, siteProblem = null, isSiteSearchBroken = false) }

        val job = host.launch({ broken(id, it) }) { search(entry) }
        searches[id] = job

        // Also when it is stopped before it starts.
        job.invokeOnCompletion {
            searches -= id
            host.update(id) { it.copy(isLookingInSites = false, progress = null) }
        }
    }

    private fun broken(id: Long, throwable: Throwable) {
        host.logger.e(throwable) { SEARCH_BROKEN }
        host.update(id) { it.copy(isSiteSearchBroken = true) }
    }

    private suspend fun search(entry: ChatEntry) {
        val looked = sourceSites.pagesFor(
            vaultPath,
            entry.task.request,
            { progress ->
                host.update(entry.id) { it.copy(progress = progress) }
            }
        )

        host.update(entry.id) { shown ->
            when (looked) {
                is Outcome.Success -> shown.copy(
                    sitePages = looked.value,
                    pickedPages = looked.value.map { it.url }.toSet()
                )

                is Outcome.Failure -> shown.copy(siteProblem = looked.error)
            }
        }
    }

    private fun toggle(intent: ChatIntent.OnSitePageToggle) = host.update(intent.id) {
        it.copy(pickedPages = it.pickedPages.toggled(intent.url))
    }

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
                readInPart = emptyList(),
                feedback = null
            )
        }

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
                        host.noteFailure(step.error)
                    }

                    if (step is AnswerStep.ReadInPart) host.update(id) { it.after(step) }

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

    // A stopped clip answer is not written as answered; its pages are kept for Retry.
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

    private companion object {
        const val SEARCH_BROKEN = "The site's pages could not be looked for"
    }
}
