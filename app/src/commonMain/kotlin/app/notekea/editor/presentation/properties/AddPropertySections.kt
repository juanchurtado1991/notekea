package app.notekea.editor.presentation.properties

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.presentation.PropertyLabels
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_custom
import app.notekea.resources.properties_section_known
import app.notekea.resources.properties_section_yours
import org.jetbrains.compose.resources.stringResource

/**
 * The sections of "Add property": known properties, then [custom] ones, without those the note has ([keys]), then "New
 * property in Settings…". Empty sections are left out.
 */
@Composable
internal fun addPropertySections(
    keys: List<String>,
    custom: List<CustomProperty>,
    onIntent: (PropertyIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    fun isThere(key: String) = keys.any { PropertyKeys.isSame(it, key) }

    val known = KnownProperty
        .entries
        .filterNot { isThere(it.key) }
        .map { property ->
            NotekeaMenuItem(
                stringResource(PropertyLabels.labelOf(property)),
                { onIntent(PropertyIntent.OnAddKnown(property)) },
                PropertyLabels.iconOf(property)
            )
        }

    val made = custom.filterNot { isThere(it.name) }.map { property ->
        NotekeaMenuItem(
            property.name,
            { onIntent(PropertyIntent.OnAddCustom(property)) },
            PropertyLabels.iconOf(property.type)
        )
    }

    val more = NotekeaMenuItem(
        stringResource(Res.string.properties_custom),
        { onIntent(PropertyIntent.OnCustomSettings) },
        NotekeaIcons.AddRow
    )

    val titled = listOf(
        Res.string.properties_section_known to known,
        Res.string.properties_section_yours to made
    ).filter { (_, items) -> items.isNotEmpty() }.map { (title, items) ->
        listOf(heading(stringResource(title))) + items
    }

    return titled + listOf(listOf(more))
}

private fun heading(text: String) = NotekeaMenuItem(text, {}, isHeading = true)

@Preview
@Composable
private fun addPropertySectionsPreview() {
    NotekeaPreviewThemes {
        Column {
            addPropertySections(
                keys = listOf(KnownProperty.STATUS.key),
                custom = listOf(CustomProperty("assignee", PropertyType.TEXT)),
                onIntent = {}
            ).flatten().forEach { Text(it.label) }
        }
    }
}
