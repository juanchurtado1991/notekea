package app.notekea.settings.presentation.suggestions

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsSwitchRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.resources.Res
import app.notekea.resources.settings_section_suggestions
import app.notekea.resources.settings_suggestions_cards
import app.notekea.resources.settings_suggestions_copies
import app.notekea.resources.settings_suggestions_dates
import app.notekea.resources.settings_suggestions_facts
import app.notekea.resources.settings_suggestions_folders
import app.notekea.resources.settings_suggestions_kinds
import app.notekea.resources.settings_suggestions_links
import app.notekea.resources.settings_suggestions_mentions
import app.notekea.resources.settings_suggestions_tasks
import app.notekea.resources.settings_suggestions_tips
import app.notekea.resources.settings_suggestions_tips_again
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Settings → Suggestions: what the Suggestions tab looks for, a switch a kind, and its tips. */
@Composable
fun SuggestionSettings(
    preferences: SuggestionPreferences,
    onIntent: (SuggestionSettingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    NotekeaSettingsPage(
        title = stringResource(resource = Res.string.settings_section_suggestions),
        modifier = modifier
    ) {
        NotekeaSettingsGroup(
            header = stringResource(resource = Res.string.settings_suggestions_kinds),
            rows = SuggestionKind.entries.map { kind ->
                {
                    NotekeaSettingsSwitchRow(
                        label = stringResource(resource = labelOf(kind = kind)),
                        isOn = kind in preferences.kinds,
                        onToggle = { onIntent(SuggestionSettingsIntent.OnKindToggle(kind = kind)) }
                    )
                }
            }
        )

        NotekeaSettingsGroup(
            rows = listOf(
                {
                    NotekeaSettingsSwitchRow(
                        label = stringResource(resource = Res.string.settings_suggestions_tips),
                        isOn = preferences.showsTips,
                        onToggle = { onIntent(SuggestionSettingsIntent.OnTipsToggle) }
                    )
                }
            )
        )

        NotekeaButton(
            text = stringResource(resource = Res.string.settings_suggestions_tips_again),
            onClick = { onIntent(SuggestionSettingsIntent.OnTipsAgain) },
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}

private fun labelOf(kind: SuggestionKind): StringResource = when (kind) {
    SuggestionKind.TASKS_LEFT -> Res.string.settings_suggestions_tasks
    SuggestionKind.DATES_COMING -> Res.string.settings_suggestions_dates
    SuggestionKind.BROKEN_LINKS -> Res.string.settings_suggestions_links
    SuggestionKind.DUPLICATES -> Res.string.settings_suggestions_copies
    SuggestionKind.MENTIONS -> Res.string.settings_suggestions_mentions
    SuggestionKind.FOLDERS -> Res.string.settings_suggestions_folders
    SuggestionKind.CARDS -> Res.string.settings_suggestions_cards
    SuggestionKind.CONTRADICTIONS -> Res.string.settings_suggestions_facts
}

@Preview
@Composable
private fun SuggestionSettingsPreview() {
    NotekeaPreviewThemes {
        SuggestionSettings(preferences = SuggestionPreferences(), onIntent = {})
    }
}
