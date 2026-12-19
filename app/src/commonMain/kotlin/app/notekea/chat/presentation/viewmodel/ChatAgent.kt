package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.ChatLoop
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.SourceTrust

/**
 * The agent in the chat (4.7), for [ChatViewModel]: every request worked on by the one loop, move after move, each
 * move listed on its entry, and its end shown as the usual card (its plan, confirmed before anything changes) or as
 * what it found.
 */
internal class ChatAgent(
    private val vaultPath: String,
    private val actions: ChatActions,
    private val host: ChatHost,
    private val loop: ChatLoop
) {
    /**
     * The entry worked on by the loop, its end to come; asked of a note or a folder, its [scope] is those notes. The
     * reply of the chat's own that the loop hands back (talk, help, the overview), null when the turn ended here. The
     * turn speaks the language of the person's [message], whatever language its [task] is worded in.
     */
    suspend fun takeOver(
        id: Long,
        task: String,
        message: String,
        notes: Collection<NoteEntry>,
        history: List<ChatExchange>,
        lastNotes: List<String>,
        lastProperties: List<String>,
        openNote: RelativePath?,
        scope: Set<RelativePath>?,
        done: List<ActionStep> = emptyList(),
        waiting: List<ActionStep> = emptyList()
    ): ChatReply? {
        host.update(id) { it.copy(step = ChatStep.WORKING) }

        // The model is told the names of the notes it may look in, and the folders, tags and properties of the vault:
        // the person's, never Notekea's own folder ("make_cards" of the folder Notekea, dogfood 2026-12-07).
        val own = TurnSetup.ownOf(notes = notes)

        val looked = scope?.let { only ->
            own.filter {
                it.file.path in only
            }
        } ?: own

        val context = actions.contextOf(
            request = task,
            notes = own,
            looked = looked,
            openNote = openNote
        ).copy(
            history = history,
            lastNotes = lastNotes,
            lastProperties = lastProperties,
            charts = host.charts.map { it.value }.sorted(),
            language = SpokenLanguage.inChat(text = message, history = history),
            asksBeforePages = loop.asksBeforePages(),
            waiting = waiting,
            done = done
        )

        // With the memory turned off, a question back offers no Remember.
        val isRemembering = loop.isRemembering()

        val steps = loop.runTurn(
            task = task,
            vaultPath = vaultPath,
            notes = loop.notesFor(notes = notes),
            context = context,
            openNote = openNote,
            scope = scope
        )

        val replies = mutableListOf<ChatReply>()

        steps.collect { step ->
            // The window acts outside the state's update, which may run more than once.
            if (step is AgentStep.Shown) {
                step.steps.forEach { host.emit(ChatEffect.Show(step = it)) }
            }

            if (step is AgentStep.Replied) {
                replies += replyOf(kind = step.kind, task = task, scope = scope)
            }

            // A failing model ends the turn as a failing answer does: on the question and on the chat.
            if (step is AgentStep.Failed) {
                val failed = AnswerStep.Failed(error = ChatError.Model(error = step.error))
                return@collect host.follow(id, failed)
            }

            // What the person asks the chat to remember is kept at once, its card done with its Undo: a card to
            // confirm left it unkept (the developer, 2026-12-10). Any other change waits for Do it.
            val isKept =
                step is AgentStep.Proposed && step.steps.all { it.kind == ActionKind.REMEMBER }

            val shown = shownOf(
                step = DoneAgain.of(step = step, done = done),
                isRemembering = isRemembering,
                language = context.language
            )

            host.update(id) { entry -> entry.after(step = shown) }

            if (isKept) {
                host
                    .state
                    .value
                    .entries
                    .firstOrNull { it.id == id }
                    ?.let { actions.confirm(entry = it, notes = notes) }
            }
        }

        return replies.firstOrNull()
    }

    /** [message], or the [earlier] request going on with it when it only goes on with that one. */
    suspend fun requestOf(message: String, earlier: String?): String =
        loop.runTurn.router.requestOf(task = message, earlier = earlier)

    /** Whether [message] asks to keep the last [answer] as a note, word for word: "ok save that", "guárdalo". */
    suspend fun isSaveAsked(message: String, answer: String): Boolean =
        loop.runTurn.router.isSaveAsked(task = message, answer = answer)

    /** Whether [message] takes the chat's offer to search the web for [question]: "dale", "yes please". */
    suspend fun isSearchTaken(message: String, question: String): Boolean =
        loop.runTurn.router.isSearchTaken(task = message, question = question)

    // With the memory off, a question back offers no Remember. A line kept at once is answered by the code, as the
    // model's reply still asked to confirm (third batch case 38, 2026-12-11).
    private fun shownOf(
        step: AgentStep,
        isRemembering: Boolean,
        language: String?
    ): AgentStep = when {
        step is AgentStep.Asked && !isRemembering -> {
            step.copy(remembering = null)
        }

        step is AgentStep.Proposed && step.steps.all { it.kind == ActionKind.REMEMBER } -> {
            step.copy(summary = RememberedReply.of(steps = step.steps, language = language))
        }

        else -> {
            step
        }
    }

    // Talk asked of one note is about it ("what do you think of it?").
    private fun replyOf(
        kind: WorkKind,
        task: String,
        scope: Set<RelativePath>?
    ): ChatReply = when (kind) {
        WorkKind.HELP -> ChatReply.Help(request = task)
        WorkKind.OVERVIEW -> ChatReply.Overview
        else -> ChatReply.Talk(note = scope?.singleOrNull())
    }
}
