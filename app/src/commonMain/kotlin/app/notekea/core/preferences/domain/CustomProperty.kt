package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.PropertyType

/** A property the person made in Settings → Properties: its [name] and [type], offered by "Add property". */
data class CustomProperty(
    val name: String,
    val type: PropertyType
)
