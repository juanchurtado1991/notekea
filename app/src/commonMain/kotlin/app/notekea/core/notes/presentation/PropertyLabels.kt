package app.notekea.core.notes.presentation

import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.properties_known_created
import app.notekea.resources.properties_known_due
import app.notekea.resources.properties_known_status
import app.notekea.resources.properties_known_tags
import app.notekea.resources.properties_type_date
import app.notekea.resources.properties_type_number
import app.notekea.resources.properties_type_text
import org.jetbrains.compose.resources.StringResource

/** The names and icons of the known properties and of the types a custom one can have, the same everywhere. */
object PropertyLabels {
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
