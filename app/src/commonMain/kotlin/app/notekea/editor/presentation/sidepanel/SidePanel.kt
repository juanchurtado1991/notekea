package app.notekea.editor.presentation.sidepanel

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.sidepanel.SidePanelMode
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.core.notes.domain.sidepanel.SidePanelSection
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaSectionHeader
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegment
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegmentedControl
import app.notekea.core.presentation.designsystem.components.layout.NotekeaFold
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.motionTween
import app.notekea.core.presentation.designsystem.theme.sidebarSurface
import app.notekea.core.presentation.platform.label
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.noteinfo.NoteInfo
import app.notekea.editor.presentation.noteinfo.NoteInfoRows
import app.notekea.resources.Res
import app.notekea.resources.note_info_title
import app.notekea.resources.side_panel_chat
import app.notekea.resources.side_panel_inspector
import app.notekea.resources.side_panel_minimize
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_HEIGHT_DP = 480
private const val PREVIEW_WIDTH_DP = 300

/**
 * The panel on the right of the editor, in the mode [preferences] keep: Inspector | Chat. The inspector's sections fold
 * on their own; the outline is beside the note, in its margin. A tab that is no note shows its own [inspector].
 */
@Composable
fun SidePanel(
    preferences: SidePanelPreferences,
    platformConventions: PlatformConventions,
    actions: SidePanelActions,
    info: NoteInfo?,
    modifier: Modifier = Modifier,
    inspector: (@Composable () -> Unit)? = null,
    connections: @Composable ColumnScope.(
        isOpen: Boolean,
        onToggle: () -> Unit
    ) -> Unit = { _, _ -> },
    chat: @Composable () -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.sidebarSurface
    ) {
        Column(modifier = Modifier.padding(vertical = NotekeaDimensions.SpacingXs)) {
            PanelHeader(
                mode = preferences.mode,
                platformConventions = platformConventions,
                actions = actions
            )

            // Inspector and Chat fade into each other, so the switch reads as one panel changing.
            Crossfade(
                targetState = preferences.mode,
                animationSpec = motionTween(durationMillis = NotekeaDimensions.MOTION_SHORT_MILLIS)
            ) { mode ->
                when {
                    mode == SidePanelMode.CHAT -> {
                        chat()
                    }

                    inspector != null -> {
                        inspector()
                    }

                    else -> {
                        InspectorSections(
                            foldedSections = preferences.foldedSections,
                            actions = actions,
                            info = info,
                            connections = connections
                        )
                    }
                }
            }
        }
    }
}

/** Inspector | Chat, and the button that minimizes the panel. */
@Composable
private fun PanelHeader(
    mode: SidePanelMode,
    platformConventions: PlatformConventions,
    actions: SidePanelActions
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            start = NotekeaDimensions.SpacingS,
            end = NotekeaDimensions.SpacingXs,
            bottom = NotekeaDimensions.SpacingXs
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaSegmentedControl(
            segments = listOf(
                NotekeaSegment(
                    icon = NotekeaIcons.Inspector,
                    label = stringResource(Res.string.side_panel_inspector)
                ),
                NotekeaSegment(
                    icon = NotekeaIcons.Chat,
                    label = stringResource(Res.string.side_panel_chat)
                )
            ),
            selectedIndex = SidePanelMode.entries.indexOf(element = mode),
            onSelect = { actions.onModeSelect(SidePanelMode.entries[it]) }
        )

        Spacer(modifier = Modifier.weight(weight = 1f))

        MinimizeButton(platformConventions = platformConventions, onMinimize = actions.onHide)
    }
}

/**
 * The inspector's sections while a note is open: Connections, which take what Note info leaves and scroll inside it,
 * then Note info.
 */
@Composable
private fun InspectorSections(
    foldedSections: Set<SidePanelSection>,
    actions: SidePanelActions,
    info: NoteInfo?,
    connections: @Composable ColumnScope.(isOpen: Boolean, onToggle: () -> Unit) -> Unit
) {
    if (info == null) return

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(weight = 1f, fill = false)) {
            connections(SidePanelSection.CONNECTIONS !in foldedSections) {
                actions.onSectionToggle(SidePanelSection.CONNECTIONS)
            }
        }

        NoteInfoSection(
            info = info,
            isOpen = SidePanelSection.NOTE_INFO !in foldedSections,
            actions = actions
        )
    }
}

@Composable
private fun MinimizeButton(platformConventions: PlatformConventions, onMinimize: () -> Unit) {
    NotekeaIconButton(
        icon = NotekeaIcons.Minimize,
        label = stringResource(resource = Res.string.side_panel_minimize),
        onClick = onMinimize,
        shortcutHint = platformConventions.toggleSidePanelShortcut.label(
            operatingSystem = platformConventions.operatingSystem
        ),
        takesFocus = false
    )
}

/** A hairline between sections, then Note info: its rows while it is open. */
@Composable
private fun NoteInfoSection(info: NoteInfo, isOpen: Boolean, actions: SidePanelActions) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NotekeaDimensions.SpacingM, vertical = NotekeaDimensions.SpacingS)
            .height(height = NotekeaDimensions.BorderWidth)
            .background(color = MaterialTheme.colorScheme.outline)
    )

    NotekeaSectionHeader(
        title = stringResource(resource = Res.string.note_info_title),
        isOpen = isOpen,
        onToggle = { actions.onSectionToggle(SidePanelSection.NOTE_INFO) }
    )

    NotekeaFold(isOpen = isOpen) { NoteInfoRows(info = info) }
}

@Composable
private fun SidePanelPreviewFrame(
    foldedSections: Set<SidePanelSection> = emptySet(),
    mode: SidePanelMode = SidePanelMode.INSPECTOR
) {
    NotekeaPreviewThemes {
        Box(
            modifier = Modifier.size(width = PREVIEW_WIDTH_DP.dp, height = PREVIEW_HEIGHT_DP.dp)
        ) {
            SidePanel(
                preferences = SidePanelPreferences(mode = mode, foldedSections = foldedSections),
                platformConventions = EditorPreviewData.platformConventions,
                actions = SidePanelActions(onModeSelect = {}, onSectionToggle = {}, onHide = {}),
                info = EditorPreviewData.info
            )
        }
    }
}

@Preview
@Composable
private fun SidePanelPreview() {
    SidePanelPreviewFrame()
}

@Preview
@Composable
private fun SidePanelChatModePreview() {
    SidePanelPreviewFrame(mode = SidePanelMode.CHAT)
}

@Preview
@Composable
private fun SidePanelFoldedPreview() {
    SidePanelPreviewFrame(foldedSections = setOf(SidePanelSection.NOTE_INFO))
}
