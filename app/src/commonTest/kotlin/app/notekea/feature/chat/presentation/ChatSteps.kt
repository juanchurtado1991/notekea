package app.notekea.feature.chat.presentation

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

internal fun TestScope.ready(viewModel: ChatViewModel, notes: List<NoteEntry>? = null): ChatViewModel {
    notes?.let { viewModel.onIntent(ChatIntent.OnNotesChange(it)) }
    send(viewModel, ChatIntent.OnIndexChange(true))
    return viewModel
}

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
