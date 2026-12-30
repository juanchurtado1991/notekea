package app.notekea.feature.editor.presentation

import androidx.compose.runtime.Immutable
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.editor.presentation.model.EditorEffect

@Immutable
data class EditorCallbacks(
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
    val onBeforeOpen: suspend (RelativePath) -> Unit
)
