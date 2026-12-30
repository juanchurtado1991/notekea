package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.ui.mvi.ViewModelHost
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.context.WorkContext
import app.notekea.feature.chat.presentation.model.ChatEffect
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatState
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

internal class ChatHost(
    host: ViewModelHost<ChatState, ChatEffect>,
    val logger: Logger
) : ViewModelHost<ChatState, ChatEffect> by host {
    var notes: Collection<NoteEntry> = emptyList()
    var charts: Collection<RelativePath> = emptyList()
    var activeNote: RelativePath? = null

    private val changesUnderWay = MutableStateFlow(0)

    val working: WorkContext? get() = state.value.shared

    suspend fun changing(change: suspend () -> Unit) {
        changesUnderWay.update { it + 1 }

        try {
            change()
        } finally {
            changesUnderWay.update { it - 1 }
        }
    }

    suspend fun changesEnded() {
        changesUnderWay.first { it == 0 }
    }

    fun update(id: Long, change: (ChatEntry) -> ChatEntry) = reduce { it.withEntry(id, change) }

    fun follow(id: Long, step: AnswerStep) {
        update(id) { it.after(step) }
        if (step is AnswerStep.Failed) noteFailure(step.error)
    }

    fun noteFailure(error: ChatError) {
        val model = (error as? ChatError.Model)?.error ?: return
        reduce { it.copy(model = ModelReadiness.of(model)) }
    }
}
