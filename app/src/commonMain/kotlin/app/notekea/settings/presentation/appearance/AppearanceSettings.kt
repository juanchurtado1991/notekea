package app.notekea.settings.presentation.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegment
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegmentedControl
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSwitch
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsSwitchRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaThemeCard
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.ColorThemeSchemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.appearance_mode
import app.notekea.resources.appearance_mode_dark
import app.notekea.resources.appearance_mode_group
import app.notekea.resources.appearance_mode_hint
import app.notekea.resources.appearance_mode_light
import app.notekea.resources.appearance_mode_system
import app.notekea.resources.appearance_reduce_motion
import app.notekea.resources.appearance_reduce_motion_hint
import app.notekea.resources.appearance_save_failed
import app.notekea.resources.appearance_system_accent
import app.notekea.resources.appearance_system_accent_hint
import app.notekea.resources.appearance_theme
import app.notekea.resources.settings_section_appearance
import app.notekea.resources.theme_canvas
import app.notekea.resources.theme_forest
import app.notekea.resources.theme_graphite
import app.notekea.resources.theme_harbor
import app.notekea.resources.theme_paper
import app.notekea.resources.theme_sepia
import app.notekea.resources.theme_sky
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val THEMES_PER_ROW = 3

/**
 * Settings → Appearance: the mode (System, Light or Dark), reduce motion and the color themes as a grid
 * of cards, three per row, each with its light and dark sketch; the chosen one is outlined and checked. It scrolls when
 * the dialog is too short for it.
 */
@Composable
fun AppearanceSettings(
    state: AppearanceState,
    onIntent: (AppearanceIntent) -> Unit,
    modifier: Modifier = Modifier,
    spotlight: SettingsSpotlight? = null
) {
    NotekeaSettingsPage(
        stringResource(Res.string.settings_section_appearance),
        modifier
    ) {
        if (state.hasSaveFailed) {
            Text(
                stringResource(Res.string.appearance_save_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        NotekeaSettingsGroup(
            header = stringResource(Res.string.appearance_mode_group),
            rows = listOf(
                {
                    NotekeaSpotlight(
                        spotlight?.serialFor(SettingsPlace.APPEARANCE_MODE)
                    ) { ModeChoice(state.appearance.mode, onIntent) }
                },
                {
                    val shown = spotlight?.serialFor(SettingsPlace.APPEARANCE_REDUCE_MOTION)

                    NotekeaSpotlight(shown) {
                        ReduceMotionChoice(
                            state.appearance.reduceMotion,
                            onIntent
                        )
                    }
                }
            ),
            footnote = stringResource(Res.string.appearance_mode_hint)
        )

        NotekeaSpotlight(
            spotlight?.serialFor(SettingsPlace.APPEARANCE_THEME)
        ) {
            NotekeaSettingsGroup(
                listOf(
                    { ThemeChoice(state.appearance.theme, onIntent) },
                    {
                        val shown = spotlight?.serialFor(SettingsPlace.APPEARANCE_SYSTEM_ACCENT)

                        NotekeaSpotlight(shown) {
                            SystemAccentChoice(
                                state.appearance.usesSystemAccent,
                                onIntent
                            )
                        }
                    }
                ),
                header = stringResource(Res.string.appearance_theme),
                footnote = stringResource(Res.string.appearance_system_accent_hint)
            )
        }
    }
}

@Composable
private fun ModeChoice(mode: ThemeMode, onIntent: (AppearanceIntent) -> Unit) {
    NotekeaSettingsRow(stringResource(Res.string.appearance_mode)) {
        NotekeaSegmentedControl(
            listOf(
                NotekeaSegment(
                    icon = NotekeaIcons.ModeSystem,
                    label = stringResource(Res.string.appearance_mode_system)
                ),
                NotekeaSegment(
                    icon = NotekeaIcons.ModeLight,
                    label = stringResource(Res.string.appearance_mode_light)
                ),
                NotekeaSegment(
                    icon = NotekeaIcons.ModeDark,
                    label = stringResource(Res.string.appearance_mode_dark)
                )
            ),
            MODES.indexOf(mode),
            { onIntent(AppearanceIntent.OnModeChoose(MODES[it])) }
        )
    }
}

@Composable
private fun ReduceMotionChoice(isOn: Boolean, onIntent: (AppearanceIntent) -> Unit) {
    val label = stringResource(Res.string.appearance_reduce_motion)

    NotekeaSettingsSwitchRow(
        label,
        isOn,
        { onIntent(AppearanceIntent.OnReduceMotionToggle) },
        detail = stringResource(Res.string.appearance_reduce_motion_hint)
    )
}

@Composable
private fun SystemAccentChoice(isOn: Boolean, onIntent: (AppearanceIntent) -> Unit) {
    val label = stringResource(Res.string.appearance_system_accent)

    NotekeaSettingsSwitchRow(
        label,
        isOn,
        { onIntent(AppearanceIntent.OnSystemAccentToggle) }
    )
}

@Composable
private fun ThemeChoice(theme: ColorTheme, onIntent: (AppearanceIntent) -> Unit) {
    Column(
        Modifier.padding(NotekeaDimensions.SpacingM),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        ColorTheme
            .entries
            .chunked(size = THEMES_PER_ROW)
            .forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
                ) {
                    row.forEach { each ->
                        NotekeaThemeCard(
                            stringResource(nameOf(each)),
                            ColorThemeSchemes.of(each, false),
                            ColorThemeSchemes.of(each, true),
                            each == theme,
                            { onIntent(AppearanceIntent.OnThemeChoose(each)) }
                        )
                    }
                }
            }
    }
}

/** The name a theme is shown with. */
private fun nameOf(theme: ColorTheme): StringResource = when (theme) {
    ColorTheme.HARBOR -> Res.string.theme_harbor
    ColorTheme.PAPER -> Res.string.theme_paper
    ColorTheme.GRAPHITE -> Res.string.theme_graphite
    ColorTheme.SKY -> Res.string.theme_sky
    ColorTheme.CANVAS -> Res.string.theme_canvas
    ColorTheme.SEPIA -> Res.string.theme_sepia
    ColorTheme.FOREST -> Res.string.theme_forest
}

private val MODES = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)

@Preview
@Composable
private fun AppearanceSettingsPreview() {
    NotekeaPreviewThemes {
        AppearanceSettings(
            AppearanceState(Appearance(ColorTheme.PAPER)),
            {}
        )
    }
}
