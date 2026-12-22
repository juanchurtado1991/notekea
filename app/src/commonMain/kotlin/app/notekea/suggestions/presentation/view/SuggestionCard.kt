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
    val words = wordsOf(suggestion)

    NotekeaCard(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxSize().padding(NotekeaDimensions.SpacingS),
            Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    words.icon,
                    null,
                    Modifier.size(NotekeaDimensions.IconSize),
                    MaterialTheme.colorScheme.primary
                )

                Text(
                    words.title,
                    Modifier
                        .weight(weight = 1f)
                        .padding(start = NotekeaDimensions.SpacingS),
                    style = MaterialTheme.typography.titleSmall
                )

                NotekeaIconButton(
                    NotekeaIcons.Close,
                    stringResource(Res.string.suggestions_dismiss),
                    onDismiss
                )
            }

            // The words take the room the card has, so the buttons sit at the bottom of every card of a row.
            Text(
                words.detail,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
                NotekeaButton(
                    words.action,
                    onAct,
                    style = NotekeaButtonStyle.SECONDARY
                )

                NotekeaButton(
                    stringResource(Res.string.suggestions_not_now),
                    onSnooze,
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
            NotekeaIcons.Tasks,
            stringResource(
                resource = Res.string.suggestions_tasks_title,
                readableDate(suggestion.date, false)
            ),
            tasksOf(suggestion = suggestion) + "\n" + where,
            stringResource(Res.string.suggestions_tasks_action)
        )

        is Suggestion.DateComing -> SuggestionWords(
            NotekeaIcons.Calendar,
            stringResource(
                resource = Res.string.suggestions_date_title,
                readableDate(suggestion.date)
            ),
            suggestion.words + "\n" + where,
            stringResource(Res.string.suggestions_date_action)
        )

        is Suggestion.BrokenLink -> SuggestionWords(
            NotekeaIcons.NoteLink,
            stringResource(resource = Res.string.suggestions_link_title, suggestion.target),
            where,
            stringResource(Res.string.suggestions_link_action)
        )

        is Suggestion.Mentions -> SuggestionWords(
            NotekeaIcons.NoteLink,
            stringResource(Res.string.suggestions_mentions_title),
            namesOf(targets = suggestion.targets) + "\n" + where,
            stringResource(Res.string.suggestions_mentions_action)
        )

        is Suggestion.Contradiction -> SuggestionWords(
            NotekeaIcons.CalloutWarning,
            stringResource(
                resource = Res.string.suggestions_fact_title,
                suggestion.target.nameWithoutExtension
            ),
            suggestion.words + "\n" + where,
            stringResource(Res.string.suggestions_fact_action)
        )

        is Suggestion.NoCards -> wordsOfNoCards(suggestion)

        is Suggestion.Folder -> wordsOfFolder(suggestion)

        is Suggestion.Duplicate -> wordsOfDuplicate(suggestion)
    }
}

@Composable
private fun wordsOfNoCards(suggestion: Suggestion.NoCards) = SuggestionWords(
    NotekeaIcons.Study,
    stringResource(Res.string.suggestions_cards_title),
    stringResource(
        resource = Res.string.suggestions_cards_body,
        suggestion.path.nameWithoutExtension,
        suggestion.folder.value
    ),
    stringResource(Res.string.suggestions_cards_action)
)

@Composable
private fun wordsOfFolder(suggestion: Suggestion.Folder) = SuggestionWords(
    NotekeaIcons.Folder,
    stringResource(
        resource = Res.string.suggestions_folder_title,
        suggestion.folder.value
    ),
    stringResource(
        resource = Res.string.suggestions_folder_body,
        suggestion.path.nameWithoutExtension,
        suggestion.folder.value
    ),
    stringResource(Res.string.suggestions_folder_action)
)

@Composable
private fun wordsOfDuplicate(suggestion: Suggestion.Duplicate) = SuggestionWords(
    NotekeaIcons.Duplicate,
    stringResource(Res.string.suggestions_copy_title),
    stringResource(
        resource = Res.string.suggestions_copy_body,
        suggestion.path.bare(),
        suggestion.copy.bare()
    ),
    stringResource(Res.string.suggestions_copy_action)
)

private fun namesOf(targets: List<RelativePath>): String = targets.joinToString(", ") { it.nameWithoutExtension }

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
    val path = RelativePath("Recipes/Arepas.md")

    NotekeaPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
            SuggestionCard(
                Suggestion.BrokenLink(
                    path,
                    12,
                    "Hogao",
                    0..5
                ),
                {},
                {},
                {}
            )

            SuggestionCard(
                Suggestion.DateComing(
                    path,
                    3,
                    "The contract ends 2026-12-01",
                    CalendarDate.ofIso(PREVIEW_DATE) ?: return@Column,
                    0..10
                ),
                {},
                {},
                {}
            )

            Spacer(Modifier.size(NotekeaDimensions.SpacingS))
        }
    }
}
