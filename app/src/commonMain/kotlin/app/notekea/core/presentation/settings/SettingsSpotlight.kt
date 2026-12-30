package app.notekea.core.presentation.settings

import app.notekea.core.settings.domain.SettingsPlace

data class SettingsSpotlight(val place: SettingsPlace, val serial: Int) {
    fun serialFor(place: SettingsPlace): Int? = serial.takeIf { this.place == place }
}
