package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys

/** Which names a new custom property can have: one a property can have that no known or custom one has, in any case. */
object CustomNames {
    fun isFree(name: String, preferences: PropertyPreferences): Boolean {
        val taken = KnownProperty.entries.map { it.key } + preferences.custom.map { it.name }
        val isTaken = taken.any { it.equals(other = name, ignoreCase = true) }
        return PropertyKeys.isValid(key = name, existing = emptyList()) && !isTaken
    }
}
