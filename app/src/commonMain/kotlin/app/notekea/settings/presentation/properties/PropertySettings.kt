package app.notekea.settings.presentation.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.settings_properties_intro
import app.notekea.resources.settings_section_properties
import org.jetbrains.compose.resources.stringResource

private const val COLUMNS = 2

/**
 * Settings → Properties (design E, the developer's pick of 2026-12-14): a card for each property, the ones Notekea
 * knows then the person's, two a row, each with the switch that puts it in new notes and the value it starts at;
 * "+ New property" under them, then the statuses. The page scrolls as the cards grow.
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
        Text(
            text = stringResource(resource = Res.string.settings_properties_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val cards: List<@Composable (Modifier) -> Unit> = KnownProperty.entries.map { property ->
            @Composable { cardModifier: Modifier ->
                KnownPropertyCard(
                    property = property,
                    preferences = preferences,
                    onIntent = onIntent,
                    modifier = cardModifier
                )
            }
        } + preferences.custom.map { property ->
            @Composable { cardModifier: Modifier ->
                CustomPropertyCard(
                    property = property,
                    onIntent = onIntent,
                    modifier = cardModifier
                )
            }
        }

        val newNoteShownAt = spotlight?.serialFor(place = SettingsPlace.PROPERTIES_NEW_NOTE)
        val customShownAt = spotlight?.serialFor(place = SettingsPlace.PROPERTIES_CUSTOM)
        val statusesShownAt = spotlight?.serialFor(place = SettingsPlace.PROPERTIES_STATUSES)

        NotekeaSpotlight(shownAt = newNoteShownAt) { CardGrid(cards = cards) }

        NotekeaSpotlight(shownAt = customShownAt) {
            NewPropertyCard(preferences = preferences, onIntent = onIntent)
        }

        NotekeaSpotlight(shownAt = statusesShownAt) {
            StatusesGroup(preferences = preferences, onIntent = onIntent)
        }
    }
}

/** The cards two a row, both of a row as tall as the taller. */
@Composable
private fun CardGrid(cards: List<@Composable (Modifier) -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
        cards.chunked(size = COLUMNS).forEach { row ->
            Row(
                modifier = Modifier.height(intrinsicSize = IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
            ) {
                row.forEach { card -> card(Modifier.weight(weight = 1f).fillMaxHeight()) }

                repeat(times = COLUMNS - row.size) {
                    Spacer(modifier = Modifier.weight(weight = 1f))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PropertySettingsPreview() {
    NotekeaPreviewThemes {
        PropertySettings(
            preferences = PropertyPreferences(
                custom = listOf(
                    CustomProperty(name = "assignee", type = PropertyType.TEXT, start = "Juan")
                )
            ),
            onIntent = {},
            spotlight = null
        )
    }
}
