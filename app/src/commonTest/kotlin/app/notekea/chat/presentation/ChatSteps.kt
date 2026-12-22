package app.notekea.chat.presentation

import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.notes.domain.NoteEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

/** Tells [viewModel] the vault is indexed, with [notes] read when a test gives them. */
internal fun TestScope.ready(viewModel: ChatViewModel, notes: List<NoteEntry>? = null): ChatViewModel {
    notes?.let { viewModel.onIntent(ChatIntent.OnNotesChange(it)) }
    send(viewModel, ChatIntent.OnIndexChange(true))
    return viewModel
}

/** Asks [question] and lets its turn end; the entry it left, the chat's last. */
internal fun TestScope.ask(viewModel: ChatViewModel, question: String): ChatEntry {
    viewModel.onIntent(ChatIntent.OnQuestionChange(question))
    send(viewModel, ChatIntent.OnSend)
    return viewModel.state.value.entries
        .last()
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.send(viewModel: ChatViewModel, intent: ChatIntent) {
    viewModel.onIntent(intent)
    advanceUntilIdle()
}
