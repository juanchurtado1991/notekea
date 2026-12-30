package app.notekea.feature.editor.presentation.properties

import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.properties.PropertyPreferencesStore
import kotlin.time.Clock

class PropertyTools(
    val localCalendar: LocalCalendar,
    val clock: Clock,
    val preferences: PropertyPreferencesStore
)
