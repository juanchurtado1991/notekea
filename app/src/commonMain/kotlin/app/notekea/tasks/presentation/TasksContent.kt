package app.notekea.tasks.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaNotice
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegment
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegmentedControl
import app.notekea.core.presentation.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolButton
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolMenu
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.tasks_all_folders
import app.notekea.resources.tasks_all_tags
import app.notekea.resources.tasks_by_date
import app.notekea.resources.tasks_by_note
import app.notekea.resources.tasks_count
import app.notekea.resources.tasks_done_label
import app.notekea.resources.tasks_empty_message
import app.notekea.resources.tasks_empty_title
import app.notekea.resources.tasks_filter_folder
import app.notekea.resources.tasks_filter_tag
import app.notekea.resources.tasks_hide_done
import app.notekea.resources.tasks_notice_dismiss
import app.notekea.resources.tasks_show_done
import app.notekea.resources.tasks_when_done
import app.notekea.resources.tasks_when_later
import app.notekea.resources.tasks_when_no_date
import app.notekea.resources.tasks_when_overdue
import app.notekea.resources.tasks_when_this_week
import app.notekea.resources.tasks_when_today
import app.notekea.resources.tasks_write_failed
import app.notekea.tasks.domain.TaskGroup
import app.notekea.tasks.domain.TaskGrouping
import app.notekea.tasks.domain.TaskList
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskView
import app.notekea.tasks.domain.TaskWhen
import org.jetbrains.compose.resources.stringResource

private const val LIST_MAX_WIDTH_DP = 760
private const val HEAD = "head"
private const val ROW = "row"

/**
 * The Tasks tab: the vault's open tasks in groups, one per note or per date; a box checks its task in its note and a
 * task's text opens it there.
 */
@Composable
fun TasksContent(
    state: TasksState,
    onIntent: (TasksIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        TasksBar(state.view, state.list, onIntent)

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (state.isWriteFailed) WriteFailed(onIntent)

        when {
            state.isLoading -> {
                Spacer(Modifier.weight(1f))
            }

            state.list.groups.isEmpty() -> {
                EmptyTasks(Modifier.weight(1f))
            }

            else -> {
                TaskGroups(
                    state.list,
                    onIntent,
                    Modifier.weight(1f)
                )
            }
        }

        if (!state.isLoading) TasksFoot(state.list)
    }
}

@Composable
private fun WriteFailed(onIntent: (TasksIntent) -> Unit) {
    NotekeaNotice(
        stringResource(Res.string.tasks_write_failed),
        NotekeaIcons.CalloutWarning,
        stringResource(Res.string.tasks_notice_dismiss),
        { onIntent(TasksIntent.OnNoticeDismiss) },
        Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingS)
    )
}

@Composable
private fun TasksBar(view: TaskView, list: TaskList, onIntent: (TasksIntent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(
            NotekeaDimensions.SpacingM,
            NotekeaDimensions.SpacingXs
        ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        NotekeaSegmentedControl(
            listOf(
                NotekeaSegment(
                    icon = NotekeaIcons.Note,
                    label = stringResource(Res.string.tasks_by_note)
                ),
                NotekeaSegment(
                    icon = NotekeaIcons.Today,
                    label = stringResource(Res.string.tasks_by_date)
                )
            ),
            view.grouping.ordinal,
            {
                onIntent(TasksIntent.OnGroupingChange(TaskGrouping.entries[it]))
            }
        )

        Spacer(Modifier.weight(1f))

        LimitMenus(view, list, onIntent)

        val doneLabel = if (view.showsDone) {
            Res.string.tasks_hide_done
        } else {
            Res.string.tasks_show_done
        }

        NotekeaToolButton(
            NotekeaIcons.TasksShowDone,
            stringResource(doneLabel),
            { onIntent(TasksIntent.OnShowDoneToggle) }
        )
    }
}

@Composable
private fun LimitMenus(view: TaskView, list: TaskList, onIntent: (TasksIntent) -> Unit) {
    NotekeaToolMenu(
        NotekeaIcons.Folder,
        view.folder ?: stringResource(Res.string.tasks_filter_folder),
        limitSections(
            stringResource(Res.string.tasks_all_folders),
            list.folders,
            view.folder,
            { onIntent(TasksIntent.OnFolderChange(it)) }
        )
    )

    NotekeaToolMenu(
        NotekeaIcons.Tag,
        view.tag ?: stringResource(Res.string.tasks_filter_tag),
        limitSections(
            stringResource(Res.string.tasks_all_tags),
            list.tags,
            view.tag,
            { onIntent(TasksIntent.OnTagChange(it)) }
        )
    )
}

/** "All", which takes the limit away, then the [values] it can be limited to. */
private fun limitSections(
    all: String,
    values: List<String>,
    chosen: String?,
    onChoose: (String?) -> Unit
): List<List<NotekeaMenuItem>> = listOf(
    listOf(
        NotekeaMenuItem(
            all,
            { onChoose(null) },
            isChecked = chosen == null
        )
    ),
    values.map {
        NotekeaMenuItem(
            it,
            { onChoose(it) },
            isChecked = it == chosen
        )
    }
).filter { it.isNotEmpty() }

@Composable
private fun EmptyTasks(modifier: Modifier) {
    Box(
        modifier.fillMaxWidth(),
        Alignment.Center
    ) {
        EmptyState(
            stringResource(Res.string.tasks_empty_title),
            stringResource(Res.string.tasks_empty_message)
        )
    }
}

@Composable
private fun TaskGroups(list: TaskList, onIntent: (TasksIntent) -> Unit, modifier: Modifier) {
    val scroll = rememberLazyListState()

    NotekeaLazyScrollArea(scroll, modifier) {
        LazyColumn(
            state = scroll,
            modifier = Modifier.fillMaxSize().testTag(TestTags.TASKS),
            contentPadding = PaddingValues(
                NotekeaDimensions.SpacingXl,
                NotekeaDimensions.SpacingS
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            list.groups.forEachIndexed { groupIndex, group ->
                item(keyOf(group), HEAD) {
                    TaskGroupHead(
                        group,
                        groupIndex == 0,
                        Modifier.widthIn(max = LIST_MAX_WIDTH_DP.dp)
                    )
                }

                itemsIndexed(
                    group.rows,
                    { _, row ->
                        row.path.value + row.task.stateIndex
                    },
                    { _, _ -> ROW }
                ) { index, row ->
                    TaskGroupRow(
                        row,
                        group is TaskGroup.OfNote,
                        index == group.rows.lastIndex,
                        onIntent,
                        Modifier.widthIn(max = LIST_MAX_WIDTH_DP.dp)
                    )
                }
            }
        }
    }
}

private fun keyOf(group: TaskGroup): String = when (group) {
    is TaskGroup.OfNote -> group.path.value
    is TaskGroup.OfDate -> group.date.name
}

@Composable
private fun TasksFoot(list: TaskList) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Text(
        stringResource(resource = Res.string.tasks_count, list.open, list.total),
        Modifier.fillMaxWidth().padding(vertical = NotekeaDimensions.SpacingXs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Preview
@Composable
private fun TasksContentPreview() {
    NotekeaPreviewThemes { TasksContent(TasksPreviewData.state, {}) }
}
