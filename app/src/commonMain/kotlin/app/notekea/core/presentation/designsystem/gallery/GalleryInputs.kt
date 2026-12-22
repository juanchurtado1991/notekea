package app.notekea.core.presentation.designsystem.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaFindBar
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaListItem
import app.notekea.core.presentation.designsystem.components.NotekeaTreeItem
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSkeletonRow
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.components.fields.NotekeaInlineTextField
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTitleField
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

@Composable
internal fun ButtonsSection() {
    Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaButton(BUTTON_OPEN_FOLDER, {}, shortcutHint = BUTTON_OPEN_SHORTCUT)
        NotekeaButton(BUTTON_CANCEL, {}, style = NotekeaButtonStyle.SECONDARY)
        NotekeaButton(BUTTON_DELETE, {}, style = NotekeaButtonStyle.DESTRUCTIVE)
        NotekeaButton(BUTTON_REMOVE, {}, style = NotekeaButtonStyle.TEXT)
        NotekeaButton(BUTTON_DISABLED, {}, enabled = false)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        NotekeaIconButton(
            NotekeaIcons.NewNote,
            BUTTON_NEW_NOTE,
            {},
            shortcutHint = BUTTON_NEW_NOTE_SHORTCUT
        )

        NotekeaIconButton(NotekeaIcons.NewFolder, BUTTON_NEW_FOLDER, {})

        NotekeaIconButton(
            NotekeaIcons.SortByName,
            BUTTON_SORT,
            {},
            enabled = false
        )
    }
}

/** The inputs of a note page: its editable title and the Find in note bar. */
@Composable
private fun PageInputsSamples() {
    var title by remember { mutableStateOf(NOTE_PRICING) }

    var findQuery by remember { mutableStateOf("") }

    NotekeaTitleField(
        title,
        { title = it },
        NOTE_PRICING
    )

    var isTaskDone by remember { mutableStateOf(false) }

    NotekeaCheckbox(
        isTaskDone,
        { isTaskDone = !isTaskDone },
        SEARCH_LABEL
    )

    val matchLabel = if (findQuery.isEmpty()) "" else FIND_COUNT

    NotekeaFindBar(
        findQuery,
        { findQuery = it },
        matchLabel,
        {},
        {},
        { findQuery = "" }
    )
}

@Composable
internal fun InputsSection() {
    var query by remember { mutableStateOf("") }

    var selectedNote by remember { mutableIntStateOf(0) }

    PageInputsSamples()

    NotekeaTextField(
        query,
        { query = it },
        placeholder = SAMPLE_PLACEHOLDER
    )

    NotekeaCard {
        NotekeaListItem(
            NOTE_PRICING,
            { selectedNote = 0 },
            supportingText = NOTE_FOLDER_PROJECTS,
            selected = selectedNote == 0
        )

        NotekeaListItem(
            NOTE_MEETING,
            { selectedNote = 1 },
            supportingText = NOTE_FOLDER_JOURNAL,
            selected = selectedNote == 1,
            trailingContent = {
                Text(NOTE_EDITED, style = MaterialTheme.typography.bodySmall)
            }
        )

        NotekeaListItem(
            NOTE_ARCHIVE,
            {},
            supportingText = NOTE_MISSING,
            enabled = false,
            trailingContent = {
                NotekeaButton(
                    BUTTON_LOCATE,
                    {},
                    style = NotekeaButtonStyle.SECONDARY
                )
            }
        )
    }
}

@Composable
internal fun TreeSection() {
    var isExpanded by remember { mutableStateOf(true) }

    Column(Modifier.width(TREE_WIDTH_DP.dp)) {
        NotekeaTreeItem(
            TREE_FOLDER_PROJECTS,
            icon = if (isExpanded) NotekeaIcons.FolderOpen else NotekeaIcons.Folder,
            depth = 0,
            onClick = { isExpanded = !isExpanded },
            isExpanded = isExpanded,
            onToggleExpanded = { isExpanded = !isExpanded },
            trailingText = TREE_COUNT_PROJECTS
        )

        if (isExpanded) TreeSectionChildren()
        NotekeaSkeletonRow(SKELETON_SHORT_FRACTION)

        NotekeaSkeletonRow(SKELETON_LONG_FRACTION, depth = 1)
    }
}

@Composable
private fun TreeSectionChildren() {
    var renamed by remember { mutableStateOf(TREE_NOTE_RENAMED) }

    NotekeaTreeItem(
        TREE_FOLDER_GARDEN,
        icon = NotekeaIcons.Folder,
        depth = 1,
        onClick = {},
        isExpanded = false
    )

    NotekeaTreeItem(
        TREE_NOTE_TOMATO,
        icon = NotekeaIcons.Note,
        depth = 1,
        onClick = {},
        selected = true,
        focused = true
    )

    NotekeaTreeItem(
        TREE_NOTE_TOMATO,
        icon = NotekeaIcons.Note,
        depth = 1,
        onClick = {},
        labelContent = {
            NotekeaInlineTextField(
                renamed,
                { renamed = it },
                {},
                {}
            )
        }
    )
}
