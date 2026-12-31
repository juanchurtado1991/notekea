package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.language.SpokenLanguage
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.tools.change.AccountNumbers
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.RunTurnUseCase
import app.notekea.feature.chat.domain.turn.TurnSetup
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.presentation.model.ChatEffect
import app.notekea.feature.chat.presentation.model.ChatStep
import kotlinx.coroutines.flow.first

internal class ChatAgent(
    private val vaultPath: String,
    private val context: ChatContext,
    private val actions: ChatActions,
    private val host: ChatHost,
    private val runTurn: RunTurnUseCase,
    private val preferencesStore: AppPreferencesStore,
    private val vaultGuide: VaultGuide,
    replyLines: ReplyLines
) {
    private val rememberedReply = RememberedReply(replyLines)

    private var toldCut = emptyList<String>()

    suspend fun takeOver(request: AgentRequest): ChatReply? {
        val id = request.entry.id
        val task = request.task
        val scope = request.scope
        val notes = host.notes
        val cut = vaultGuide.cutIn(vaultPath, notes)
        val isCutTold = cut == toldCut
        toldCut = cut
        host.update(id) { it.copy(step = ChatStep.WORKING, guideCut = if (isCutTold) emptyList() else cut) }

        val own = TurnSetup.ownOf(notes)
        val preferences = preferencesStore.observe().first()

        val turnContext = context
            .contextOf(
                request = task.text,
                notes = own,
                looked = TurnSetup.lookedOf(own, scope),
                openNote = request.openNote
            ).copy(
                history = request.history,
                lastNotes = request.lastNotes.map { it.path },
                lastMade = request.lastNotes.filter { it.isMade }.map { it.path },
                lastProperties = request.lastProperties,
                searched = request.searched,
                charts = host.charts.map { it.value }.sorted(),
                language = SpokenLanguage.inChat(request.entry.question, request.history),
                asksBeforePages = preferences.asksBeforePages,
                waiting = request.waiting,
                done = request.done
            )

        val isRemembering = preferences.chatMemory

        val steps = runTurn(
            task,
            vaultPath,
            seenOf(notes, isRemembering),
            turnContext,
            request.openNote,
            scope
        )

        val replies = mutableListOf<ChatReply>()

        steps.collect { step ->
            // The window acts outside the state's update, which may run more than once.
            if (step is AgentStep.Shown) {
                step.steps.forEach { host.emit(ChatEffect.Show(it)) }
            }

            if (step is AgentStep.Replied) {
                replies += replyOf(step, task.text, scope)
            }

            if (step is AgentStep.Failed) {
                val failed = AnswerStep.Failed(ChatError.Model(step.error))
                return@collect host.follow(id, failed)
            }

            val isKept = step is AgentStep.Proposed && isKeptAtOnce(step)

            val put = DoneAgain.of(step, request.done)

            val shown = shownOf(
                // One kept at once leaves the card before it waiting.
                if (isKept) put else ReplacedCard.of(put, request.waiting),
                isRemembering,
                turnContext.language
            )

            host.update(id) { entry -> entry.after(shown) }

            if (isKept) {
                host.state.value
                    .entryOf(id)
                    ?.let { host.changing { actions.confirm(it) } }
            }
        }

        return replies.firstOrNull()
    }

    // Memory lines are done at once, their card shown with its Undo; one with an account number waits for Do it.
    private fun isKeptAtOnce(card: AgentStep.Proposed): Boolean = card.steps.all {
        it.kind == ActionKind.REMEMBER && !AccountNumbers.mayBeIn(it.text.orEmpty())
    }

    private fun seenOf(notes: Collection<NoteEntry>, isRemembering: Boolean): Collection<NoteEntry> {
        if (isRemembering) return notes
        return notes.filterNot { MemoryNote.isMemory(it.file.path) }
    }

    private suspend fun shownOf(
        step: AgentStep,
        isRemembering: Boolean,
        language: String?
    ): AgentStep = when {
        step is AgentStep.Asked && !isRemembering -> {
            step.copy(remembering = null)
        }

        step is AgentStep.Proposed && isKeptAtOnce(step) -> {
            rememberedReply.under(step, vaultGuide.memoryOf(vaultPath, host.notes), language)
        }

        else -> {
            step
        }
    }

    private fun replyOf(
        step: AgentStep.Replied,
        task: String,
        scope: Set<RelativePath>?
    ): ChatReply = when (step.kind) {
        WorkKind.HELP -> ChatReply.Help(task, step.topics)
        WorkKind.OVERVIEW -> ChatReply.Overview
        else -> ChatReply.Talk(scope?.singleOrNull())
    }
}
