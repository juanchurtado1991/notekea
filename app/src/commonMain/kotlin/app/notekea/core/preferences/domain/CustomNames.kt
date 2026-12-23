package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys

/** A valid property name that is not a known nor a custom property's ([PropertyKeys.isSame]). */
object CustomNames {
    fun isFree(name: String, preferences: PropertyPreferences): Boolean {
        val taken = KnownProperty.entries.map { it.key } + preferences.custom.map { it.name }
        return PropertyKeys.isValid(name, taken)
    }
}
