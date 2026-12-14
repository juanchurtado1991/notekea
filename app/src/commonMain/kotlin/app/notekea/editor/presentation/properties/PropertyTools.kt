package app.notekea.editor.presentation.properties

import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import kotlin.time.Clock

/**
 * What the editor needs for the properties above the note: today's date where the user is, for a
 * new date property, and the person's [preferences] (the statuses); given together so its constructor stays short.
 */
class PropertyTools(
    val localCalendar: LocalCalendar,
    val clock: Clock,
    val preferences: PropertyPreferencesStore
)
