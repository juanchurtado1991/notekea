package app.notekea.suggestions.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.readableDate
import app.notekea.resources.Res
import app.notekea.resources.suggestions_cards_action
import app.notekea.resources.suggestions_cards_body
import app.notekea.resources.suggestions_cards_title
import app.notekea.resources.suggestions_copy_action
import app.notekea.resources.suggestions_copy_body
import app.notekea.resources.suggestions_copy_title
import app.notekea.resources.suggestions_date_action
import app.notekea.resources.suggestions_date_title
import app.notekea.resources.suggestions_dismiss
import app.notekea.resources.suggestions_fact_action
import app.notekea.resources.suggestions_fact_title
import app.notekea.resources.suggestions_folder_action
import app.notekea.resources.suggestions_folder_body
import app.notekea.resources.suggestions_folder_title
import app.notekea.resources.suggestions_link_action
import app.notekea.resources.suggestions_link_title
import app.notekea.resources.suggestions_mentions_action
import app.notekea.resources.suggestions_mentions_title
import app.notekea.resources.suggestions_not_now
import app.notekea.resources.suggestions_tasks_action
import app.notekea.resources.suggestions_tasks_more
import app.notekea.resources.suggestions_tasks_title
import app.notekea.resources.suggestions_where
import app.notekea.suggestions.domain.Suggestion
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_DATE = "2026-12-01"

/**
 * A suggestion's card: what was found, where (the note and its line), its action ([onAct]), Not now ([onSnooze])
 * and ✕, Don't suggest this again ([onDismiss]).
 */
@Composable
internal fun SuggestionCard(
    suggestion: Suggestion,
    onAct: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val words = wordsOf(suggestion = suggestion)

    NotekeaCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(all = NotekeaDimensions.SpacingS),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = words.icon,
                    contentDescription = null,
                    modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                    tint = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = words.title,
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(start = NotekeaDimensions.SpacingS),
                    style = MaterialTheme.typography.titleSmall
                )

                NotekeaIconButton(
                    icon = NotekeaIcons.Close,
                    label = stringResource(resource = Res.string.suggestions_dismiss),
                    onClick = onDismiss
                )
            }

            // The words take the room the card has, so the buttons sit at the bottom of every card of a row.
            Text(
                text = words.detail,
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
                NotekeaButton(
                    text = words.action,
                    onClick = onAct,
                    style = NotekeaButtonStyle.SECONDARY
                )

                NotekeaButton(
                    text = stringResource(resource = Res.string.suggestions_not_now),
                    onClick = onSnooze,
                    style = NotekeaButtonStyle.TEXT
                )
            }
        }
    }
}

@Composable
private fun wordsOf(suggestion: Suggestion): SuggestionWords {
    val where = stringResource(
        resource = Res.string.suggestions_where,
        suggestion.path.nameWithoutExtension,
        suggestion.line
    )

    return when (suggestion) {
        is Suggestion.TasksLeft -> SuggestionWords(
            icon = NotekeaIcons.Tasks,
            title = stringResource(
                resource = Res.string.suggestions_tasks_title,
                readableDate(date = suggestion.date, withYear = false)
            ),
            detail = tasksOf(suggestion = suggestion) + "\n" + where,
            action = stringResource(resource = Res.string.suggestions_tasks_action)
        )

        is Suggestion.DateComing -> SuggestionWords(
            icon = NotekeaIcons.Calendar,
            title = stringResource(
                resource = Res.string.suggestions_date_title,
                readableDate(date = suggestion.date)
            ),
            detail = suggestion.words + "\n" + where,
            action = stringResource(resource = Res.string.suggestions_date_action)
        )

        is Suggestion.BrokenLink -> SuggestionWords(
            icon = NotekeaIcons.NoteLink,
            title = stringResource(resource = Res.string.suggestions_link_title, suggestion.target),
            detail = where,
            action = stringResource(resource = Res.string.suggestions_link_action)
        )

        is Suggestion.Mentions -> SuggestionWords(
            icon = NotekeaIcons.NoteLink,
            title = stringResource(resource = Res.string.suggestions_mentions_title),
            detail = namesOf(targets = suggestion.targets) + "\n" + where,
            action = stringResource(resource = Res.string.suggestions_mentions_action)
        )

        is Suggestion.Contradiction -> SuggestionWords(
            icon = NotekeaIcons.CalloutWarning,
            title = stringResource(
                resource = Res.string.suggestions_fact_title,
                suggestion.target.nameWithoutExtension
            ),
            detail = suggestion.words + "\n" + where,
            action = stringResource(resource = Res.string.suggestions_fact_action)
        )

        is Suggestion.NoCards -> wordsOfNoCards(suggestion = suggestion)

        is Suggestion.Folder -> wordsOfFolder(suggestion = suggestion)

        is Suggestion.Duplicate -> wordsOfDuplicate(suggestion = suggestion)
    }
}

@Composable
private fun wordsOfNoCards(suggestion: Suggestion.NoCards) = SuggestionWords(
    icon = NotekeaIcons.Study,
    title = stringResource(resource = Res.string.suggestions_cards_title),
    detail = stringResource(
        resource = Res.string.suggestions_cards_body,
        suggestion.path.nameWithoutExtension,
        suggestion.folder.value
    ),
    action = stringResource(resource = Res.string.suggestions_cards_action)
)

@Composable
private fun wordsOfFolder(suggestion: Suggestion.Folder) = SuggestionWords(
    icon = NotekeaIcons.Folder,
    title = stringResource(
        resource = Res.string.suggestions_folder_title,
        suggestion.folder.value
    ),
    detail = stringResource(
        resource = Res.string.suggestions_folder_body,
        suggestion.path.nameWithoutExtension,
        suggestion.folder.value
    ),
    action = stringResource(resource = Res.string.suggestions_folder_action)
)

@Composable
private fun wordsOfDuplicate(suggestion: Suggestion.Duplicate) = SuggestionWords(
    icon = NotekeaIcons.Duplicate,
    title = stringResource(resource = Res.string.suggestions_copy_title),
    detail = stringResource(
        resource = Res.string.suggestions_copy_body,
        suggestion.path.bare(),
        suggestion.copy.bare()
    ),
    action = stringResource(resource = Res.string.suggestions_copy_action)
)

private fun namesOf(targets: List<RelativePath>): String =
    targets.joinToString(separator = ", ") { it.nameWithoutExtension }

// The first task, and how many more.
@Composable
private fun tasksOf(suggestion: Suggestion.TasksLeft): String {
    val first = suggestion.tasks.first().text
    val more = suggestion.tasks.size - 1
    if (more == 0) return first
    return stringResource(resource = Res.string.suggestions_tasks_more, first, more)
}

@Preview
@Composable
private fun SuggestionCardPreview() {
    val path = RelativePath(value = "Recipes/Arepas.md")

    NotekeaPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
            SuggestionCard(
                suggestion = Suggestion.BrokenLink(
                    path = path,
                    line = 12,
                    target = "Hogao",
                    place = 0..5
                ),
                onAct = {},
                onSnooze = {},
                onDismiss = {}
            )

            SuggestionCard(
                suggestion = Suggestion.DateComing(
                    path = path,
                    line = 3,
                    words = "The contract ends 2026-12-01",
                    date = CalendarDate.ofIso(text = PREVIEW_DATE) ?: return@Column,
                    place = 0..10
                ),
                onAct = {},
                onSnooze = {},
                onDismiss = {}
            )

            Spacer(modifier = Modifier.size(size = NotekeaDimensions.SpacingS))
        }
    }
}
