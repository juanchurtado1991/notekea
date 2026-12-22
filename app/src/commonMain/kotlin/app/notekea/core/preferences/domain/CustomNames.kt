package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys

/** A valid property name no known or custom property has, in any case. */
object CustomNames {
    fun isFree(name: String, preferences: PropertyPreferences): Boolean {
        val taken = KnownProperty.entries.map { it.key } + preferences.custom.map { it.name }
        val isTaken = taken.any { it.equals(name, true) }
        return PropertyKeys.isValid(name, emptyList()) && !isTaken
    }
}
