package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelHost
import co.touchlab.kermit.Logger

/**
 * What the chat's parts (answering, actions, agent mode) share with [ChatViewModel], which routes the intents to them:
 * besides the state, the vault's [notes] and [charts] and the note open in the window ([activeNote]).
 */
internal class ChatHost(
    host: ViewModelHost<ChatState, ChatEffect>,
    val logger: Logger
) : ViewModelHost<ChatState, ChatEffect> by host {
    var notes: Collection<NoteEntry> = emptyList()
    var charts: Collection<RelativePath> = emptyList()
    var activeNote: RelativePath? = null

    /** Where the person is, as the model may be told ([ChatState.shared]). */
    val working: WorkContext? get() = state.value.shared

    fun update(id: Long, change: (ChatEntry) -> ChatEntry) = reduce { it.withEntry(id, change) }

    /** An answer's next step shown in its turn, which is written to the history once, when its work ends. */
    fun follow(id: Long, step: AnswerStep) {
        update(id) { it.after(step) }
        if (step is AnswerStep.Failed) noteFailure(step.error)
    }

    /** What a failed answer says of the model, when it is the model's failure. */
    fun noteFailure(error: ChatError) {
        val model = (error as? ChatError.Model)?.error ?: return
        reduce { it.copy(model = ModelReadiness.of(model)) }
    }
}
