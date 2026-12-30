package app.notekea.feature.settings.presentation.appearance

import app.notekea.core.appearance.domain.Appearance

data class AppearanceState(val appearance: Appearance = Appearance(), val hasSaveFailed: Boolean = false)
