package app.notekea.editor.presentation.properties

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.presentation.PropertyLabels
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_already
import app.notekea.resources.properties_custom
import app.notekea.resources.properties_custom_hint
import org.jetbrains.compose.resources.stringResource

/**
 * The sections of "Add property" (the developer's design, 2026-12-14): the properties Notekea knows, then the [custom]
 * ones made in Settings, one the note already has ([keys]) shown but not offered, then "Custom property…", which opens
 * Settings → Properties to make another.
 */
@Composable
internal fun addPropertySections(
    keys: List<String>,
    custom: List<CustomProperty>,
    onIntent: (EditorIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    val already = stringResource(resource = Res.string.properties_already)

    val known = KnownProperty.entries.map { property ->
        val isThere = keys.any { it.equals(other = property.key, ignoreCase = true) }

        NotekeaMenuItem(
            label = stringResource(resource = PropertyLabels.labelOf(property = property)),
            onClick = { onIntent(PropertyIntent.OnAddKnown(property = property)) },
            icon = PropertyLabels.iconOf(property = property),
            enabled = !isThere,
            supportingText = already.takeIf { isThere }
        )
    }

    val made = custom.map { property ->
        val isThere = keys.any { it.equals(other = property.name, ignoreCase = true) }

        NotekeaMenuItem(
            label = property.name,
            onClick = { onIntent(PropertyIntent.OnAddCustom(property = property)) },
            icon = PropertyLabels.iconOf(type = property.type),
            enabled = !isThere,
            supportingText = already.takeIf { isThere }
        )
    }

    val more = NotekeaMenuItem(
        label = stringResource(resource = Res.string.properties_custom),
        onClick = { onIntent(PropertyIntent.OnCustomSettings) },
        icon = NotekeaIcons.AddRow,
        supportingText = stringResource(resource = Res.string.properties_custom_hint)
    )

    return listOfNotNull(known, made.takeIf { it.isNotEmpty() }, listOf(more))
}

@Preview
@Composable
private fun addPropertySectionsPreview() {
    NotekeaPreviewThemes {
        Column {
            addPropertySections(
                keys = listOf(KnownProperty.STATUS.key),
                custom = listOf(CustomProperty(name = "assignee", type = PropertyType.TEXT)),
                onIntent = {}
            ).flatten().forEach { Text(text = it.label) }
        }
    }
}
