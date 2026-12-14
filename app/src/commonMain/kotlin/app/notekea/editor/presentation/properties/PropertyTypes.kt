package app.notekea.editor.presentation.properties

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.domain.PropertyType
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_already
import app.notekea.resources.properties_custom
import app.notekea.resources.properties_known_created
import app.notekea.resources.properties_known_due
import app.notekea.resources.properties_known_status
import app.notekea.resources.properties_known_tags
import app.notekea.resources.properties_type_date
import app.notekea.resources.properties_type_number
import app.notekea.resources.properties_type_text
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The properties "Add property" offers, with their names and icons, in menu order. */
internal object PropertyTypes {
    fun iconOf(type: PropertyType): ImageVector = when (type) {
        PropertyType.TEXT -> NotekeaIcons.PropertyText
        PropertyType.NUMBER -> NotekeaIcons.PropertyNumber
        PropertyType.DATE -> NotekeaIcons.PropertyDate
    }

    fun iconOf(property: KnownProperty): ImageVector = when (property) {
        KnownProperty.CREATED, KnownProperty.DUE -> NotekeaIcons.PropertyDate
        KnownProperty.TAGS -> NotekeaIcons.Tag
        KnownProperty.STATUS -> NotekeaIcons.PropertyStatus
    }

    /** Its name on screen, which Settings → Properties shows too. */
    fun labelOf(property: KnownProperty): StringResource = when (property) {
        KnownProperty.CREATED -> Res.string.properties_known_created
        KnownProperty.TAGS -> Res.string.properties_known_tags
        KnownProperty.DUE -> Res.string.properties_known_due
        KnownProperty.STATUS -> Res.string.properties_known_status
    }

    fun labelOf(type: PropertyType): StringResource = when (type) {
        PropertyType.TEXT -> Res.string.properties_type_text
        PropertyType.NUMBER -> Res.string.properties_type_number
        PropertyType.DATE -> Res.string.properties_type_date
    }
}

/**
 * The sections of "Add property" (the developer's design, 2026-12-14): the properties Notekea knows, one the note
 * already has ([keys]) shown but not offered, then "Custom property", whose types are beside it.
 */
@Composable
internal fun addPropertySections(
    keys: List<String>,
    onIntent: (EditorIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    val already = stringResource(resource = Res.string.properties_already)

    val known = KnownProperty.entries.map { property ->
        val isThere = property.key in keys

        NotekeaMenuItem(
            label = stringResource(resource = PropertyTypes.labelOf(property = property)),
            onClick = { onIntent(PropertyIntent.OnAddKnown(property = property)) },
            icon = PropertyTypes.iconOf(property = property),
            enabled = !isThere,
            supportingText = already.takeIf { isThere }
        )
    }

    val types = PropertyType.entries.map { type ->
        NotekeaMenuItem(
            label = stringResource(resource = PropertyTypes.labelOf(type = type)),
            onClick = { onIntent(PropertyIntent.OnAdd(type = type)) },
            icon = PropertyTypes.iconOf(type = type)
        )
    }

    val custom = NotekeaMenuItem(
        label = stringResource(resource = Res.string.properties_custom),
        onClick = {},
        icon = NotekeaIcons.AddRow,
        items = listOf(types)
    )

    return listOf(known, listOf(custom))
}
