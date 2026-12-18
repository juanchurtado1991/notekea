package app.notekea.editor.presentation.sidepanel

import androidx.compose.runtime.Immutable
import app.notekea.core.notes.domain.sidepanel.SidePanelMode
import app.notekea.core.notes.domain.sidepanel.SidePanelSection

/**
 * What the side panel's controls do: Inspector or Chat chosen ([onModeSelect]), a section's header clicked
 * ([onSectionToggle]) and the hide button ([onHide]).
 */
@Immutable
class SidePanelActions(
    val onModeSelect: (SidePanelMode) -> Unit,
    val onSectionToggle: (SidePanelSection) -> Unit,
    val onHide: () -> Unit
)
