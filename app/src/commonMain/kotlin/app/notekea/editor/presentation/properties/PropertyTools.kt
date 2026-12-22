package app.notekea.editor.presentation.properties

import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import kotlin.time.Clock

/**
 * What the editor needs for properties (today's date for a new date property, the statuses), grouped so its constructor
 * stays short.
 */
class PropertyTools(
    val localCalendar: LocalCalendar,
    val clock: Clock,
    val preferences: PropertyPreferencesStore
)
