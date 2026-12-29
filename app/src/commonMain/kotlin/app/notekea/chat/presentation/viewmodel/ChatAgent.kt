package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.change.AccountNumbers
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.RunTurnUseCase
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.preferences.domain.AppPreferencesStore
import kotlinx.coroutines.flow.first

/**
 * The agent in the chat for [ChatViewModel]: every request goes through the one loop, each move listed on its entry,
 * ending in the usual card or what it found.
 */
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

    // What was last told of the person's notes for the chat, said again only when it changes.
    private var toldCut = emptyList<String>()

    /**
     * Works on [request] with the loop; returns the chat's own reply the loop hands back (talk, help, the overview),
     * or null. The turn speaks the language of the person's message, whatever the task is worded in.
     */
    suspend fun takeOver(request: AgentRequest): ChatReply? {
        val id = request.entry.id
        val task = request.task
        val scope = request.scope
        val notes = host.notes
        val cut = vaultGuide.cutIn(vaultPath, notes)
        val isCutTold = cut == toldCut
        toldCut = cut
        host.update(id) { it.copy(step = ChatStep.WORKING, guideCut = if (isCutTold) emptyList() else cut) }

        // The model is told the names of the notes it may look in, and the folders, tags and properties of the vault:
        // the person's, never Notekea's own folder, which "make_cards" would otherwise take as a folder of notes.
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

        // With the memory turned off (Settings → Chat memory), a question back offers no Remember, and the turn does
        // not see the memory's note.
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

            // A failing model ends the turn as a failing answer does: on the question and on the chat.
            if (step is AgentStep.Failed) {
                val failed = AnswerStep.Failed(ChatError.Model(step.error))
                return@collect host.follow(id, failed)
            }

            val isKept = step is AgentStep.Proposed && isKeptAtOnce(step)

            val shown = shownOf(
                DoneAgain.of(step, request.done),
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

    // What the person asks the chat to remember is kept at once, its card done with its Undo: a card to confirm would
    // leave it unkept. Any other change waits for Do it, as does a line with what may be an account's number.
    private fun isKeptAtOnce(card: AgentStep.Proposed): Boolean = card.steps.all {
        it.kind == ActionKind.REMEMBER && !AccountNumbers.mayBeIn(it.text.orEmpty())
    }

    // [notes] as a turn sees them: without the memory's note when the memory is turned off.
    private fun seenOf(
        notes: Collection<NoteEntry>,
        isRemembering: Boolean
    ): Collection<NoteEntry> {
        if (isRemembering) return notes
        return notes.filterNot { MemoryNote.isMemory(it.file.path) }
    }

    // With the memory off, a question back offers no Remember. A line kept at once is answered by the code, as the
    // model's reply would still ask to confirm.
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

    // Talk asked of one note is about it ("what do you think of it?").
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
