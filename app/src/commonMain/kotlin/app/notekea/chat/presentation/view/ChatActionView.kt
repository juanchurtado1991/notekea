package app.notekea.chat.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.web.domain.PageProblem
import app.notekea.resources.Res
import app.notekea.resources.chat_found_count
import app.notekea.resources.chat_found_no_tasks
import app.notekea.resources.chat_found_none
import app.notekea.resources.chat_found_tasks
import app.notekea.resources.chat_left_out
import app.notekea.resources.chat_memory_full
import app.notekea.resources.chat_page_address
import app.notekea.resources.chat_page_browser_failed
import app.notekea.resources.chat_page_failed_at
import app.notekea.resources.chat_page_large
import app.notekea.resources.chat_page_later
import app.notekea.resources.chat_page_local
import app.notekea.resources.chat_page_no_browser
import app.notekea.resources.chat_page_no_sandbox
import app.notekea.resources.chat_page_not_article
import app.notekea.resources.chat_page_offline
import app.notekea.resources.chat_page_refused
import app.notekea.resources.chat_page_slow
import app.notekea.resources.chat_problem_agent_stopped
import app.notekea.resources.chat_problem_cannot_undo
import app.notekea.resources.chat_problem_day_unasked
import app.notekea.resources.chat_problem_day_unclear
import app.notekea.resources.chat_problem_ended_early
import app.notekea.resources.chat_problem_exists
import app.notekea.resources.chat_problem_failed
import app.notekea.resources.chat_problem_folder
import app.notekea.resources.chat_problem_hour_unkept
import app.notekea.resources.chat_problem_line
import app.notekea.resources.chat_problem_long
import app.notekea.resources.chat_problem_many
import app.notekea.resources.chat_problem_missing
import app.notekea.resources.chat_problem_no_cards
import app.notekea.resources.chat_problem_no_reminders
import app.notekea.resources.chat_problem_not_backed
import app.notekea.resources.chat_problem_not_in_notes
import app.notekea.resources.chat_problem_not_kept
import app.notekea.resources.chat_problem_not_written
import app.notekea.resources.chat_problem_note
import app.notekea.resources.chat_problem_note_changed
import app.notekea.resources.chat_problem_notes_unasked
import app.notekea.resources.chat_problem_notes_unread
import app.notekea.resources.chat_problem_nothing_to_read
import app.notekea.resources.chat_problem_page
import app.notekea.resources.chat_problem_query
import app.notekea.resources.chat_problem_query_failed
import app.notekea.resources.chat_problem_shared
import app.notekea.resources.chat_problem_tags_unreadable
import app.notekea.resources.chat_problem_task
import app.notekea.resources.chat_problem_unrelated
import app.notekea.resources.chat_section_found
import app.notekea.resources.chat_shown_close_tabs
import app.notekea.resources.chat_shown_open_note
import app.notekea.resources.chat_shown_open_today
import app.notekea.resources.chat_shown_panel
import app.notekea.resources.chat_shown_search
import app.notekea.resources.chat_shown_source
import app.notekea.resources.chat_shown_split
import app.notekea.resources.chat_shown_theme
import app.notekea.resources.query_describe_unknown_tag_alone

private const val CELL_SEPARATOR = " · "

/**
 * What the chat did for a request that is not a question: the notes or tasks it found, a line per thing it showed, the
 * card of what it will write, or why it could not.
 */
@Composable
internal fun ChatActionView(entryId: Long, action: ChatAction, onIntent: (ChatIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        action.found.forEach { found ->
            FoundTable(
                found,
                { onIntent(ChatIntent.OnFoundClick(it)) }
            )
        }

        action.shown.forEach { ShownLine(it) }

        if (action.steps.isNotEmpty()) {
            ChatActionCard(entryId, action, onIntent)
        }

        // The question is over once nothing waits for it: another message took the card's place, it was cancelled, or
        // its changes to today's note were left out.
        val unclearDay = action.unclearDay
        val said = action.problem.takeUnless { it is ActionProblem.DayUnclear && unclearDay == null }

        (action.leftOut + listOfNotNull(said)).forEach { problem ->
            // Under changes still proposed or done, it says what was left out of them.
            val reason = problemText(problem)
            val isLeftOut = action.steps.isNotEmpty() && !isApart(problem)

            if (isLeftOut) {
                ChatWarningLine(replyString(Res.string.chat_left_out, reason))
            } else {
                Text(
                    reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if ((said as? ActionProblem.PageFailed)?.reason == PageProblem.NO_BROWSER) {
            ChatBrowserOffer({ onIntent(ChatIntent.OnRetry(entryId)) })
        }

        if (unclearDay != null) {
            ChatDayChoice(
                unclearDay.notes,
                { onIntent(ChatIntent.OnActionDayChoose(entryId, it)) }
            )
        }
    }
}

/** A table of notes (by their properties) or tasks, its count first, each row its note and its cells. */
@Composable
private fun FoundTable(found: FoundNotes, onRowClick: (FoundRow) -> Unit) {
    val isTasks = found.isTasks

    val count = if (isTasks) Res.string.chat_found_tasks else Res.string.chat_found_count

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        val none = if (isTasks) Res.string.chat_found_no_tasks else Res.string.chat_found_none

        val heading = if (found.rows.isEmpty()) {
            replyString(none)
        } else {
            replyString(count, found.rows.size)
        }

        Text(
            heading,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        found.rows.forEach { row ->
            FoundRowLine(
                row,
                found.columns,
                { onRowClick(row) }
            )
        }
    }
}

@Composable
private fun FoundRowLine(row: FoundRow, columns: List<String>, onClick: () -> Unit) {
    val cells = row
        .cells
        .mapIndexed { index, cell ->
            columns.getOrNull(index)?.let { "$it: $cell" } ?: cell
        }.filter { it.isNotBlank() }

    Row(
        Modifier
            .fillMaxWidth()
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = NotekeaDimensions.SpacingXs / 2)
    ) {
        Text(
            row.note.nameWithoutExtension,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        if (cells.isNotEmpty()) {
            Text(
                CELL_SEPARATOR + cells.joinToString(CELL_SEPARATOR),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShownLine(step: ActionStep) {
    val text = when (step.kind) {
        ActionKind.OPEN_NOTE -> {
            replyString(
                Res.string.chat_shown_open_note,
                step.notes
                    .firstOrNull()
                    ?.nameWithoutExtension
                    .orEmpty()
            )
        }

        ActionKind.OPEN_TODAY -> {
            replyString(Res.string.chat_shown_open_today)
        }

        ActionKind.SEARCH -> {
            replyString(Res.string.chat_shown_search, step.text.orEmpty())
        }

        ActionKind.SHOW_PANEL -> {
            replyString(Res.string.chat_shown_panel, step.panel.orEmpty())
        }

        ActionKind.SPLIT_PANE -> {
            replyString(Res.string.chat_shown_split)
        }

        ActionKind.CLOSE_OTHER_TABS -> {
            replyString(Res.string.chat_shown_close_tabs)
        }

        ActionKind.TOGGLE_SOURCE -> {
            replyString(Res.string.chat_shown_source)
        }

        else -> {
            replyString(Res.string.chat_shown_theme, step.theme.orEmpty())
        }
    }

    Text(
        "✓ $text",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun problemText(problem: ActionProblem): String = when (problem) {
    is ActionProblem.UnknownNote -> {
        replyString(Res.string.chat_problem_note, problem.name)
    }

    is ActionProblem.UnknownFolder -> {
        replyString(Res.string.chat_problem_folder, problem.name)
    }

    is ActionProblem.SharedName -> {
        replyString(Res.string.chat_problem_shared, problem.name, problem.paths.joinToString())
    }

    is ActionProblem.PageUnread -> {
        replyString(Res.string.chat_problem_page, problem.url)
    }

    is ActionProblem.Missing -> {
        replyString(Res.string.chat_problem_missing, problem.field.written)
    }

    is ActionProblem.TooManyNotes -> {
        replyString(Res.string.chat_problem_many, problem.count, problem.most)
    }

    is ActionProblem.DayUnclear -> {
        replyString(Res.string.chat_problem_day_unclear, problem.notes.joinToString { it.bare() })
    }

    is ActionProblem.Exists -> {
        replyString(Res.string.chat_problem_exists, problem.path.nameWithoutExtension)
    }

    is ActionProblem.UnknownTask -> {
        replyString(Res.string.chat_problem_task, problem.text)
    }

    is ActionProblem.UnknownLine -> {
        replyString(Res.string.chat_problem_line, problem.text)
    }

    is ActionProblem.UnknownQuery -> {
        problem.property?.let { replyString(Res.string.chat_problem_query, it) }
            ?: replyString(Res.string.chat_problem_query_failed)
    }

    is ActionProblem.UnknownTag -> {
        replyString(Res.string.query_describe_unknown_tag_alone, problem.tag)
    }

    is ActionProblem.TextTooLong -> {
        replyString(Res.string.chat_problem_long, problem.words)
    }

    ActionProblem.NotesUnread -> {
        replyString(Res.string.chat_problem_notes_unread)
    }

    is ActionProblem.Failed -> {
        replyString(Res.string.chat_problem_failed)
    }

    ActionProblem.NoCards -> {
        replyString(Res.string.chat_problem_no_cards)
    }

    is ActionProblem.NothingToRead -> {
        replyString(Res.string.chat_problem_nothing_to_read, problem.names.joinToString())
    }

    ActionProblem.NotBacked -> {
        replyString(Res.string.chat_problem_not_backed)
    }

    ActionProblem.NotInNotes -> {
        replyString(Res.string.chat_problem_not_in_notes)
    }

    ActionProblem.Unrelated -> {
        replyString(Res.string.chat_problem_unrelated)
    }

    is ActionProblem.DayUnasked -> {
        replyString(Res.string.chat_problem_day_unasked, problem.days.joinToString())
    }

    is ActionProblem.HourUnkept -> {
        replyString(Res.string.chat_problem_hour_unkept, problem.time)
    }

    ActionProblem.NoReminders -> {
        replyString(Res.string.chat_problem_no_reminders)
    }

    ActionProblem.MemoryFull -> {
        replyString(Res.string.chat_memory_full)
    }

    is ActionProblem.NotesUnasked -> {
        replyString(Res.string.chat_problem_notes_unasked, problem.names.joinToString())
    }

    ActionProblem.EndedEarly -> {
        replyString(Res.string.chat_problem_ended_early)
    }

    ActionProblem.NotKept -> {
        replyString(Res.string.chat_problem_not_kept)
    }

    is ActionProblem.NoteChanged -> {
        replyString(Res.string.chat_problem_note_changed, problem.name)
    }

    is ActionProblem.NotWritten -> {
        replyString(Res.string.chat_problem_not_written, problem.name)
    }

    is ActionProblem.TagsUnreadable -> {
        replyString(Res.string.chat_problem_tags_unreadable, problem.name)
    }

    ActionProblem.CannotUndo -> {
        replyString(Res.string.chat_problem_cannot_undo)
    }

    ActionProblem.AgentStopped -> {
        replyString(Res.string.chat_problem_agent_stopped)
    }

    is ActionProblem.PageFailed -> {
        val reason = replyString(PAGE_PROBLEMS.getValue(problem.reason))
        problem.url?.let { replyString(Res.string.chat_page_failed_at, it, reason) } ?: reason
    }

    is ActionProblem.SectionAsked -> {
        replyString(Res.string.chat_section_found, problem.section.count)
    }
}

// Whether [problem] is no change left out: said as it is.
private fun isApart(problem: ActionProblem): Boolean = when (problem) {
    ActionProblem.Unrelated,
    ActionProblem.EndedEarly,
    ActionProblem.MemoryFull,
    is ActionProblem.DayUnclear -> true

    else -> false
}

private val PAGE_PROBLEMS = mapOf(
    PageProblem.BAD_ADDRESS to Res.string.chat_page_address,
    PageProblem.LOCAL_ADDRESS to Res.string.chat_page_local,
    PageProblem.OFFLINE to Res.string.chat_page_offline,
    PageProblem.TOO_SLOW to Res.string.chat_page_slow,
    PageProblem.TOO_LARGE to Res.string.chat_page_large,
    PageProblem.REFUSED to Res.string.chat_page_refused,
    PageProblem.ASKS_LATER to Res.string.chat_page_later,
    PageProblem.NOT_ARTICLE to Res.string.chat_page_not_article,
    PageProblem.NO_BROWSER to Res.string.chat_page_no_browser,
    PageProblem.NO_SANDBOX to Res.string.chat_page_no_sandbox,
    PageProblem.BROWSER_FAILED to Res.string.chat_page_browser_failed
)

@Preview
@Composable
private fun ChatActionViewPreview() {
    NotekeaPreviewThemes {
        ChatActionView(1, ChatPreviewData.found, {})
    }
}
