package app.notekea.shell.presentation.workspace

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import kotlinx.coroutines.CompletableDeferred

/** Moving a tab before other editors save would read stale text, and the next save would falsely conflict. */
internal suspend fun saveInOtherEditors(
    path: RelativePath,
    editor: EditorViewModel,
    editors: List<EditorViewModel>
) {
    editors
        .filter {
            it !== editor && it.state.value.notePath == path
        }.forEach { other ->
            val saved = CompletableDeferred<Unit>()
            other.onIntent(EditorIntent.OnHandOver(saved))
            saved.await()
        }
}
