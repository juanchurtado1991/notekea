package app.notekea.editor.presentation.view

import androidx.compose.runtime.Stable
import app.notekea.editor.presentation.outline.OutlineTracker
import app.notekea.editor.presentation.viewmodel.ScrollMemory

/**
 * What one pane keeps for its editor while its notes change: the [tracker] the outline follows, where each note was
 * scrolled to ([scrollMemory]) and the requests to show its foot ([foot]).
 */
@Stable
class EditorPaneTools {
    val tracker = OutlineTracker()
    val scrollMemory = ScrollMemory()
    val foot = FootReveal()
}
