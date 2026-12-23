package app.notekea.settings.presentation.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.settings_properties_intro
import app.notekea.resources.settings_section_properties
import kotlinx.coroutines.CompletableDeferred
import org.jetbrains.compose.resources.stringResource

private const val COLUMNS = 2

/**
 * Settings → Properties: a card per property, the known ones then the person's, two a row, then "+ New property" and
 * the statuses. The page scrolls as the cards grow.
 */
@Composable
fun PropertySettings(
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit,
    spotlight: SettingsSpotlight?,
    modifier: Modifier = Modifier
) {
    // Registered before the fields', so it runs after them: what they commit is saved.
    KeepBeforeWindowClose {
        val done = CompletableDeferred<Unit>()
        onIntent(PropertySettingsIntent.OnFlushRequest(done))
        done.await()
        true
    }

    NotekeaSettingsPage(
        stringResource(Res.string.settings_section_properties),
        modifier
    ) {
        NotekeaMutedText(stringResource(Res.string.settings_properties_intro))

        val cards: List<@Composable (Modifier) -> Unit> = KnownProperty.entries.map { property ->
            @Composable { cardModifier: Modifier ->
                KnownPropertyCard(
                    property,
                    preferences,
                    onIntent,
                    cardModifier
                )
            }
        } + preferences.custom.map { property ->
            @Composable { cardModifier: Modifier ->
                CustomPropertyCard(
                    property,
                    onIntent,
                    cardModifier
                )
            }
        }

        val newNoteShownAt = spotlight?.serialFor(SettingsPlace.PROPERTIES_NEW_NOTE)
        val customShownAt = spotlight?.serialFor(SettingsPlace.PROPERTIES_CUSTOM)
        val statusesShownAt = spotlight?.serialFor(SettingsPlace.PROPERTIES_STATUSES)

        NotekeaSpotlight(newNoteShownAt) { CardGrid(cards) }

        NotekeaSpotlight(customShownAt) {
            NewPropertyCard(preferences, onIntent)
        }

        NotekeaSpotlight(statusesShownAt) {
            StatusesGroup(preferences, onIntent)
        }
    }
}

/** The cards two a row, both of a row as tall as the taller. */
@Composable
private fun CardGrid(cards: List<@Composable (Modifier) -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        cards.chunked(size = COLUMNS).forEach { row ->
            Row(
                Modifier.height(IntrinsicSize.Min),
                Arrangement.spacedBy(NotekeaDimensions.SpacingS)
            ) {
                row.forEach { card -> card(Modifier.weight(1f).fillMaxHeight()) }

                repeat(COLUMNS - row.size) {
                    Spacer(Modifier.weight(1f))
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
            PropertyPreferences(
                custom = listOf(
                    CustomProperty("assignee", PropertyType.TEXT, "Juan")
                )
            ),
            {},
            null
        )
    }
}
