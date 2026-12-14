package app.notekea.chat.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.context.WorkPlace
import app.notekea.chat.presentation.model.WorkPart
import app.notekea.core.presentation.designsystem.components.NotekeaChip
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_work_charts
import app.notekea.resources.chat_work_graph
import app.notekea.resources.chat_work_query
import app.notekea.resources.chat_work_remove
import app.notekea.resources.chat_work_selected
import app.notekea.resources.chat_work_settings
import app.notekea.resources.chat_work_share
import app.notekea.resources.chat_work_study
import app.notekea.resources.chat_work_suggestions
import app.notekea.resources.chat_work_tasks
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SELECTED_CHARS = 24
private const val ELLIPSIS = "…"
private const val ADD_MARK = "+ "
private const val FULL_ROUND = 50
private const val PREVIEW_WIDTH_DP = 320

private val VIEW_NAMES: Map<WorkPlace, StringResource> = mapOf(
    WorkPlace.GRAPH to Res.string.chat_work_graph,
    WorkPlace.QUERY to Res.string.chat_work_query,
    WorkPlace.TASKS to Res.string.chat_work_tasks,
    WorkPlace.STUDY to Res.string.chat_work_study,
    WorkPlace.CHARTS to Res.string.chat_work_charts,
    WorkPlace.SUGGESTIONS to Res.string.chat_work_suggestions,
    WorkPlace.SETTINGS to Res.string.chat_work_settings
)

/**
 * Above the question field, where the person is: the place with its section, told to the chat only once clicked
 * (dimmed, "+", until then: the developer's choice of 2026-12-14), and the text selected; each × takes it back.
 */
@Composable
internal fun ChatWorkChips(
    working: WorkContext,
    isPlaceShared: Boolean,
    isSelectedHidden: Boolean,
    onShare: () -> Unit,
    onRemove: (WorkPart) -> Unit,
    modifier: Modifier = Modifier
) {
    val removeLabel = stringResource(resource = Res.string.chat_work_remove)
    val selected = working.selected?.takeUnless { isSelectedHidden }

    FlowRow(
        modifier = modifier.padding(bottom = NotekeaDimensions.SpacingXs),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        if (isPlaceShared) {
            NotekeaChip(
                label = placeOf(working = working),
                onRemove = { onRemove(WorkPart.PLACE) },
                removeLabel = removeLabel
            )
        } else {
            PlaceToShare(label = placeOf(working = working), onShare = onShare)
        }

        if (selected != null) {
            val line = selected.lineSequence().first()

            val start = if (line.length > SELECTED_CHARS) {
                line.take(n = SELECTED_CHARS).trimEnd() + ELLIPSIS
            } else {
                line
            }

            NotekeaChip(
                label = stringResource(Res.string.chat_work_selected, start),
                onRemove = { onRemove(WorkPart.SELECTED) },
                removeLabel = removeLabel
            )
        }
    }
}

/** The place not told to the chat: dimmed, with a "+", and told once clicked. */
@Composable
private fun PlaceToShare(label: String, onShare: () -> Unit) {
    val shape = RoundedCornerShape(percent = FULL_ROUND)

    NotekeaChip(
        label = ADD_MARK + label,
        modifier = Modifier
            .clip(shape = shape)
            .clickable(
                onClickLabel = stringResource(resource = Res.string.chat_work_share),
                role = Role.Button,
                onClick = onShare
            )
            .pointerHoverIcon(icon = PointerIcon.Hand),
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// A note, a file or a folder by its name, a view by what the app calls it; the section after a dot.
@Composable
private fun placeOf(working: WorkContext): String {
    val view = VIEW_NAMES[working.place]

    val name = if (view != null) {
        stringResource(resource = view)
    } else {
        working.name.substringAfterLast(delimiter = '/')
    }

    return listOfNotNull(name, working.section).joinToString(separator = " · ")
}

@Preview
@Composable
private fun ChatWorkChipsPreview() {
    NotekeaPreviewThemes {
        ChatWorkChips(
            working = WorkContext(
                place = WorkPlace.NOTE,
                name = "Recipes/Arepas",
                section = "Ingredients",
                selected = "2 1/2 cups warm water"
            ),
            isPlaceShared = true,
            isSelectedHidden = false,
            onShare = {},
            onRemove = {},
            modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)
        )
    }
}
