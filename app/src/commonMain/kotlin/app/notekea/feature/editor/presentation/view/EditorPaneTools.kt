package app.notekea.feature.editor.presentation.view

import androidx.compose.runtime.Stable
import app.notekea.feature.editor.presentation.outline.OutlineTracker

@Stable
class EditorPaneTools {
    val tracker = OutlineTracker()
    val scrollMemory = ScrollMemory()
    val foot = FootReveal()
}
