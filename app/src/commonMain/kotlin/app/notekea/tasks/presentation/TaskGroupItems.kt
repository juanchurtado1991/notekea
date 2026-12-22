package app.notekea.tasks.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.LocalNoteLooks
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.readableDate
import app.notekea.resources.Res
import app.notekea.resources.tasks_done_label
import app.notekea.resources.tasks_progress
import app.notekea.resources.tasks_when_done
import app.notekea.resources.tasks_when_later
import app.notekea.resources.tasks_when_no_date
import app.notekea.resources.tasks_when_overdue
import app.notekea.resources.tasks_when_this_week
import app.notekea.resources.tasks_when_today
import app.notekea.tasks.domain.TaskGroup
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskWhen
import org.jetbrains.compose.resources.stringResource

/**
 * The head of a group in the Tasks tab's one sheet, under a hairline unless [isFirst]: a note with its icon, folder and
 * tasks done, or a date's name (Overdue in the error color, Today in the theme's) with how many tasks it holds.
 */
@Composable
internal fun TaskGroupHead(group: TaskGroup, isFirst: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        if (!isFirst) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        HeadRow(group)
    }
}

@Composable
private fun HeadRow(group: TaskGroup) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = NotekeaDimensions.SpacingM, bottom = NotekeaDimensions.SpacingXs),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        when (group) {
            is TaskGroup.OfNote -> NoteHead(group)
            is TaskGroup.OfDate -> DateHead(group)
        }
    }
}

@Composable
private fun RowScope.NoteHead(group: TaskGroup.OfNote) {
    val colors = MaterialTheme.colorScheme
    val looks = LocalNoteLooks.current
    val path = group.path.value
    val folder = group.path.parent?.value

    val progress = stringResource(
        Res.string.tasks_progress,
        group.done,
        group.total
    )

    Icon(
        looks.iconOf(path),
        null,
        Modifier.size(NotekeaDimensions.IconSize),
        colors.onSurfaceVariant
    )

    // The name and the folder take the room left, so the progress stays at the card's end.
    Row(
        Modifier.weight(1f),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        Text(
            group.path.nameWithoutExtension,
            Modifier.weight(1f, false),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (!folder.isNullOrEmpty()) {
            NotekeaMutedText(folder, maxLines = 1)
        }
    }

    NotekeaMutedText(progress, maxLines = 1)
}

@Composable
private fun RowScope.DateHead(group: TaskGroup.OfDate) {
    val colors = MaterialTheme.colorScheme

    val titleResource = when (group.date) {
        TaskWhen.OVERDUE -> Res.string.tasks_when_overdue
        TaskWhen.TODAY -> Res.string.tasks_when_today
        TaskWhen.THIS_WEEK -> Res.string.tasks_when_this_week
        TaskWhen.LATER -> Res.string.tasks_when_later
        TaskWhen.NO_DATE -> Res.string.tasks_when_no_date
        TaskWhen.DONE -> Res.string.tasks_when_done
    }

    Text(
        stringResource(titleResource),
        Modifier.weight(1f),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = dueColor(group.date) ?: colors.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )

    NotekeaMutedText(
        group.rows.size.toString(),
        maxLines = 1
    )
}

/** The color that says a task is late or for today; null for any other day. */
@Composable
private fun dueColor(due: TaskWhen): Color? = when (due) {
    TaskWhen.OVERDUE -> MaterialTheme.colorScheme.error
    TaskWhen.TODAY -> MaterialTheme.colorScheme.primary
    else -> null
}

/**
 * A task under its group's head: its box, its text, which opens it, its date (red when late, in the theme's color for
 * today) and where it is: its heading in a note's group, its note in a date's. [isLast] leaves room under the group.
 */
@Composable
internal fun TaskGroupRow(
    row: TaskRow,
    isInNote: Boolean,
    isLast: Boolean,
    onIntent: (TasksIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val task = row.task
    val colors = MaterialTheme.colorScheme
    val place = if (isInNote) task.heading else row.path.nameWithoutExtension

    Row(
        modifier.fillMaxWidth().padding(
            top = NotekeaDimensions.SpacingXs,
            bottom = if (isLast) NotekeaDimensions.SpacingM else NotekeaDimensions.SpacingXs
        ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        NotekeaCheckbox(
            task.isDone,
            { onIntent(TasksIntent.OnTaskToggle(row)) },
            stringResource(resource = Res.string.tasks_done_label, task.text)
        )

        Text(
            task.text,
            Modifier
                .weight(weight = 1f)
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .clickable(role = Role.Button) { onIntent(TasksIntent.OnTaskOpen(row)) },
            style = MaterialTheme.typography.bodyMedium,
            color = if (task.isDone) colors.onSurfaceVariant else colors.onSurface,
            textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        task.date?.let { date ->
            Text(
                readableDate(date, false),
                style = MaterialTheme.typography.bodySmall,
                color = dueColor(row.due) ?: colors.onSurfaceVariant,
                maxLines = 1
            )
        }

        place?.let { NotekeaMutedText(it, maxLines = 1) }
    }
}

@Preview
@Composable
private fun TaskGroupHeadPreview() {
    NotekeaPreviewThemes {
        Column {
            TasksPreviewData.state.list.groups
                .forEach { TaskGroupHead(it, true) }

            TaskGroupHead(
                TaskGroup.OfDate(
                    TaskWhen.OVERDUE,
                    listOf(TasksPreviewData.row)
                ),
                false
            )
        }
    }
}

@Preview
@Composable
private fun TaskGroupRowPreview() {
    NotekeaPreviewThemes {
        TaskGroupRow(TasksPreviewData.row, true, true, {})
    }
}
