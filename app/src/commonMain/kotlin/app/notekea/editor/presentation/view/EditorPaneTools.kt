package app.notekea.editor.presentation.view

import androidx.compose.runtime.Stable
import app.notekea.editor.presentation.outline.OutlineTracker

/**
 * What one pane keeps for its editor while its notes change: the outline's [tracker], each note's [scrollMemory] and
 * the requests to show its [foot].
 */
@Stable
class EditorPaneTools {
    val tracker = OutlineTracker()
    val scrollMemory = ScrollMemory()
    val foot = FootReveal()
}
