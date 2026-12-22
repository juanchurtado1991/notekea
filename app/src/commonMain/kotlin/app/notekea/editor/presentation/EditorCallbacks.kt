package app.notekea.editor.presentation

import androidx.compose.runtime.Immutable
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorEffect

/** What a pane's editor asks of the panes around it; [onBeforeOpen] runs, and is awaited, before it opens a note. */
@Immutable
data class EditorCallbacks(
    val onRenamed: (EditorEffect.Renamed) -> Unit,
    val onClosed: () -> Unit,
    val onOpenLink: (EditorEffect.OpenLink) -> Unit,
    val onOpenFile: (RelativePath) -> Unit,
    val onSearchTag: (String) -> Unit,
    val onRequestNoteLink: () -> Unit,
    val onRequestTag: (String) -> Unit,
    val onRequestTemplate: () -> Unit,
    val onPropertySettings: () -> Unit,
    val onBookmarkToggle: (RelativePath) -> Unit,
    val onDayStep: (Int) -> Unit,
    val onRevealFolder: (RelativePath) -> Unit,
    val onUnsavedKept: (EditorEffect.UnsavedKept) -> Unit,
    val onBeforeOpen: suspend (RelativePath) -> Unit
)
