package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/** Past the editor's debounces: 400 ms is enough for all but the autosave. */
private const val SETTLED_MILLIS = 400L

/** Sends [intent] to [viewModel], then lets the edits reach it and what follows them happen. */
fun TestScope.sendAndSettle(viewModel: EditorViewModel, intent: EditorIntent, millis: Long = SETTLED_MILLIS) {
    viewModel.onIntent(intent)
    settleEditor(millis)
}

/** Lets the edits made so far reach the ViewModel, and [millis] go by. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.settleEditor(millis: Long = SETTLED_MILLIS) {
    runCurrent()
    Snapshot.sendApplyNotifications()
    advanceTimeBy(millis)
    runCurrent()
}
