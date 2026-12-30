package app.notekea.editor.presentation.properties

import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import kotlin.time.Clock

class PropertyTools(
    val localCalendar: LocalCalendar,
    val clock: Clock,
    val preferences: PropertyPreferencesStore
)
