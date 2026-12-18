package app.notekea.editor.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

/** The icon of a property's type, the same on its chip and in its row. */
internal object PropertyIcons {
    /** Tags keep the `#` of the tags written in the text (the toolbar's Tag); other lists show a list. */
    private fun listIconOf(key: String) = if (PropertyKeys.isTags(key = key)) {
        NotekeaIcons.Tag
    } else {
        NotekeaIcons.PropertyList
    }

    fun of(property: NoteProperty) = when (val value = property.value) {
        is PropertyValue.Items -> {
            listIconOf(key = property.key)
        }

        is PropertyValue.Text -> {
            if (KnownProperty.isStatus(key = property.key)) {
                NotekeaIcons.PropertyStatus
            } else {
                NotekeaIcons.PropertyText
            }
        }

        is PropertyValue.Number -> {
            NotekeaIcons.PropertyNumber
        }

        is PropertyValue.Checkbox -> {
            NotekeaIcons.PropertyCheckbox
        }

        is PropertyValue.Date -> {
            NotekeaIcons.PropertyDate
        }

        is PropertyValue.Other -> {
            NotekeaIcons.PropertyOther
        }
    }
}
