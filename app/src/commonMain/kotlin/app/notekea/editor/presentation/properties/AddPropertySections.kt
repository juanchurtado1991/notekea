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
import app.notekea.resources.properties_custom
import app.notekea.resources.properties_section_known
import app.notekea.resources.properties_section_yours
import org.jetbrains.compose.resources.stringResource

/**
 * The sections of "Add property" (design C, 2026-12-18): the properties Notekea knows, then the [custom] ones made in
 * Settings, each under a small title and without those the note already has ([keys]), then "New property in
 * Settings…", which opens Settings → Properties to make another. A section with nothing left is left out.
 */
@Composable
internal fun addPropertySections(
    keys: List<String>,
    custom: List<CustomProperty>,
    onIntent: (EditorIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    fun isThere(key: String) = keys.any { it.equals(other = key, ignoreCase = true) }

    val known = KnownProperty
        .entries
        .filterNot { isThere(key = it.key) }
        .map { property ->
            NotekeaMenuItem(
                label = stringResource(resource = PropertyLabels.labelOf(property = property)),
                onClick = { onIntent(PropertyIntent.OnAddKnown(property = property)) },
                icon = PropertyLabels.iconOf(property = property)
            )
        }

    val made = custom.filterNot { isThere(key = it.name) }.map { property ->
        NotekeaMenuItem(
            label = property.name,
            onClick = { onIntent(PropertyIntent.OnAddCustom(property = property)) },
            icon = PropertyLabels.iconOf(type = property.type)
        )
    }

    val more = NotekeaMenuItem(
        label = stringResource(resource = Res.string.properties_custom),
        onClick = { onIntent(PropertyIntent.OnCustomSettings) },
        icon = NotekeaIcons.AddRow
    )

    val titled = listOf(
        Res.string.properties_section_known to known,
        Res.string.properties_section_yours to made
    ).filter { (_, items) -> items.isNotEmpty() }.map { (title, items) ->
        listOf(heading(text = stringResource(resource = title))) + items
    }

    return titled + listOf(listOf(more))
}

private fun heading(text: String) = NotekeaMenuItem(label = text, onClick = {}, isHeading = true)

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
