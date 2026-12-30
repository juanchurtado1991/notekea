package app.notekea.editor.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

internal object PropertyIcons {
    private fun listIconOf(key: String) = if (PropertyKeys.isTags(key)) {
        NotekeaIcons.Tag
    } else {
        NotekeaIcons.PropertyList
    }

    fun of(property: NoteProperty) = when (val value = property.value) {
        is PropertyValue.Items -> {
            listIconOf(property.key)
        }

        is PropertyValue.Text -> {
            if (KnownProperty.isStatus(property.key)) {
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
