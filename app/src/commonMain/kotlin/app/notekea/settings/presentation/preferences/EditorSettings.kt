package app.notekea.settings.presentation.preferences

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.LineWidth
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsChoiceRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.settings_editor_group
import app.notekea.resources.settings_editor_hint
import app.notekea.resources.settings_line_width
import app.notekea.resources.settings_line_width_full
import app.notekea.resources.settings_line_width_readable
import app.notekea.resources.settings_line_width_wide
import app.notekea.resources.settings_section_editor
import app.notekea.resources.settings_text_size
import app.notekea.resources.settings_text_size_points
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Settings → Editor: the note's text size and how wide its lines go (5.2). */
@Composable
internal fun EditorSettings(
    preferences: AppPreferences,
    onIntent: (PreferencesIntent) -> Unit,
    spotlight: SettingsSpotlight?,
    modifier: Modifier = Modifier
) {
    NotekeaSettingsPage(
        stringResource(Res.string.settings_section_editor),
        modifier
    ) {
        NotekeaSettingsGroup(
            header = stringResource(Res.string.settings_editor_group),
            rows = listOf(
                { TextSize(preferences, onIntent, spotlight) },
                { Width(preferences, onIntent, spotlight) }
            ),
            footnote = stringResource(Res.string.settings_editor_hint)
        )
    }
}

@Composable
private fun TextSize(
    preferences: AppPreferences,
    onIntent: (PreferencesIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val label = stringResource(Res.string.settings_text_size)

    NotekeaSettingsChoiceRow(
        label,
        stringResource(
            resource = Res.string.settings_text_size_points,
            preferences.textSize
        ),
        AppPreferences.TEXT_SIZES.map {
            NotekeaMenuItem(
                stringResource(resource = Res.string.settings_text_size_points, it),
                { onIntent(PreferencesIntent.OnTextSizeChoose(it)) },
                isChecked = it == preferences.textSize
            )
        },
        spotlitAt = spotlight?.serialFor(SettingsPlace.EDITOR_TEXT_SIZE)
    )
}

@Composable
private fun Width(
    preferences: AppPreferences,
    onIntent: (PreferencesIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val label = stringResource(Res.string.settings_line_width)

    NotekeaSettingsChoiceRow(
        label,
        stringResource(nameOf(preferences.lineWidth)),
        LineWidth.entries.map {
            NotekeaMenuItem(
                stringResource(nameOf(it)),
                { onIntent(PreferencesIntent.OnLineWidthChoose(it)) },
                isChecked = it == preferences.lineWidth
            )
        },
        spotlitAt = spotlight?.serialFor(SettingsPlace.EDITOR_LINE_WIDTH)
    )
}

private fun nameOf(width: LineWidth): StringResource = when (width) {
    LineWidth.READABLE -> Res.string.settings_line_width_readable
    LineWidth.WIDE -> Res.string.settings_line_width_wide
    LineWidth.FULL -> Res.string.settings_line_width_full
}

@Preview
@Composable
private fun EditorSettingsPreview() {
    NotekeaPreviewThemes {
        EditorSettings(AppPreferences(), {}, null)
    }
}
