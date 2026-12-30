package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.feature.editor.presentation.model.EditorIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/** Past the editor's debounces: 400 ms is enough for all but the autosave. */
private const val SETTLED_MILLIS = 400L

fun TestScope.sendAndSettle(viewModel: EditorViewModel, intent: EditorIntent, millis: Long = SETTLED_MILLIS) {
    viewModel.onIntent(intent)
    settleEditor(millis)
}

@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.settleEditor(millis: Long = SETTLED_MILLIS) {
    runCurrent()
    Snapshot.sendApplyNotifications()
    advanceTimeBy(millis)
    runCurrent()
}
