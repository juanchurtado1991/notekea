package app.notekea.core.presentation.settings

import app.notekea.core.settings.domain.SettingsPlace

/** A setting to show the user; [serial] grows each time, so showing it again blinks again. */
data class SettingsSpotlight(
    val place: SettingsPlace,
    val serial: Int
) {
    /** The [serial] when [place] is this one's, else null. */
    fun serialFor(place: SettingsPlace): Int? = serial.takeIf { this.place == place }
}
