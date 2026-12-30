package app.notekea.core.notes.domain.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys

object CustomNames {
    fun isFree(name: String, preferences: PropertyPreferences): Boolean {
        val taken = KnownProperty.entries.map { it.key } + preferences.custom.map { it.name }
        return PropertyKeys.isValid(name, taken)
    }
}
