package app.notekea.settings.presentation.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.presentation.PropertyLabels
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaStatusPill
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsSwitchRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.properties_status_new
import app.notekea.resources.settings_properties_new_note
import app.notekea.resources.settings_properties_new_note_hint
import app.notekea.resources.settings_properties_status_add
import app.notekea.resources.settings_properties_status_default
import app.notekea.resources.settings_properties_status_remove
import app.notekea.resources.settings_properties_statuses
import app.notekea.resources.settings_properties_statuses_hint
import app.notekea.resources.settings_properties_tags
import app.notekea.resources.settings_properties_tags_none
import app.notekea.resources.settings_section_properties
import org.jetbrains.compose.resources.stringResource

private const val TAGS_WIDTH_DP = 200
private const val TAG_SEPARATOR = ", "

/**
 * Settings → Properties (design 3, 2026-12-14): a switch for each property Notekea knows that every new note starts
 * with and its default tags, then the statuses the status property offers, each in its color, removed with its ×, a
 * new one added at the end, then the custom properties "Add property" offers.
 */
@Composable
fun PropertySettings(
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit,
    spotlight: SettingsSpotlight?,
    modifier: Modifier = Modifier
) {
    NotekeaSettingsPage(
        title = stringResource(resource = Res.string.settings_section_properties),
        modifier = modifier
    ) {
        NotekeaSpotlight(shownAt = spotlight?.serialFor(place = SettingsPlace.PROPERTIES_NEW_NOTE)) {
            NotekeaSettingsGroup(
                header = stringResource(resource = Res.string.settings_properties_new_note),
                footnote = stringResource(resource = Res.string.settings_properties_new_note_hint),
                rows = PropertyPreferences.SWITCHED.map { property ->
                    @Composable {
                        NotekeaSettingsSwitchRow(
                            label = stringResource(resource = PropertyLabels.labelOf(property = property)),
                            isOn = property in preferences.newNote,
                            onToggle = { onIntent(PropertySettingsIntent.OnNewNoteToggle(property = property)) }
                        )
                    }
                } + listOf(@Composable { TagsRow(tags = preferences.tags, onIntent = onIntent) })
            )
        }

        NotekeaSpotlight(shownAt = spotlight?.serialFor(place = SettingsPlace.PROPERTIES_STATUSES)) {
            NotekeaSettingsGroup(
                header = stringResource(resource = Res.string.settings_properties_statuses),
                footnote = stringResource(resource = Res.string.settings_properties_statuses_hint),
                rows = listOf(@Composable { DefaultStatusRow(preferences = preferences, onIntent = onIntent) }) +
                    preferences.statuses.mapIndexed { index, status ->
                        @Composable { StatusRow(status = status, index = index, onIntent = onIntent) }
                    } +
                    listOf(@Composable { NewStatusRow(onIntent = onIntent) })
            )
        }

        NotekeaSpotlight(shownAt = spotlight?.serialFor(place = SettingsPlace.PROPERTIES_CUSTOM)) {
            CustomPropertiesGroup(preferences = preferences, onIntent = onIntent)
        }
    }
}

/** The status a new status property starts at, chosen among the statuses. */
@Composable
private fun DefaultStatusRow(preferences: PropertyPreferences, onIntent: (PropertySettingsIntent) -> Unit) {
    val label = stringResource(resource = Res.string.settings_properties_status_default)

    NotekeaSettingsRow(label = label) {
        NotekeaPopUpButton(
            choice = preferences.startStatus,
            choices = preferences.statuses.map { status ->
                NotekeaMenuItem(
                    label = status,
                    onClick = { onIntent(PropertySettingsIntent.OnStatusDefault(status = status)) },
                    isChecked = status == preferences.startStatus
                )
            },
            label = label
        )
    }
}

/** The default tags, typed as a list: a new note gets `tags` only when there are some. */
@Composable
private fun TagsRow(tags: List<String>, onIntent: (PropertySettingsIntent) -> Unit) {
    NotekeaSettingsRow(label = stringResource(resource = Res.string.settings_properties_tags)) {
        NotekeaPropertyField(
            value = tags.joinToString(separator = TAG_SEPARATOR),
            onCommit = { onIntent(PropertySettingsIntent.OnTagsChange(text = it)) },
            modifier = Modifier.width(width = TAGS_WIDTH_DP.dp),
            placeholder = stringResource(resource = Res.string.settings_properties_tags_none)
        )
    }
}

@Composable
private fun StatusRow(status: String, index: Int, onIntent: (PropertySettingsIntent) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NotekeaDimensions.SpacingM, vertical = NotekeaDimensions.SpacingXs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaStatusPill(text = status, color = NotekeaColors.statusAt(index = index))

        NotekeaIconButton(
            icon = NotekeaIcons.Close,
            label = stringResource(resource = Res.string.settings_properties_status_remove, status),
            onClick = { onIntent(PropertySettingsIntent.OnStatusRemove(status = status)) }
        )
    }
}

/** A new status's name and Add, which Enter does too; the field empties once it is added. */
@Composable
private fun NewStatusRow(onIntent: (PropertySettingsIntent) -> Unit) {
    var name by remember { mutableStateOf(value = "") }

    val add = {
        onIntent(PropertySettingsIntent.OnStatusAdd(status = name))
        name = ""
    }

    NotekeaSettingsRow(label = "") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = stringResource(resource = Res.string.properties_status_new),
                onSubmit = add
            )

            NotekeaButton(
                text = stringResource(resource = Res.string.settings_properties_status_add),
                onClick = add,
                style = NotekeaButtonStyle.SECONDARY,
                enabled = name.isNotBlank()
            )
        }
    }
}

@Preview
@Composable
private fun PropertySettingsPreview() {
    NotekeaPreviewThemes {
        PropertySettings(preferences = PropertyPreferences(), onIntent = {}, spotlight = null)
    }
}
