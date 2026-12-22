package app.notekea.core.settings.domain

import app.notekea.core.notes.domain.TextFolder

/** The setting a text names ("¿dónde pongo el token?" → [SettingsPlace.SYNC_TOKEN]), by the longest of its words. */
object SettingsPlaces {
    /** The place among [places] that [text] names, or null; a tie goes to one of [topic], the section open. */
    fun named(
        text: String,
        topic: SettingsTopic? = null,
        places: List<SettingsPlace> = SettingsPlace.entries
    ): SettingsPlace? {
        val plain = TextFolder.spaced(text)

        return places
            .map { place ->
                val score = place.words.maxOf { word ->
                    val wanted = TextFolder.spaced(word)
                    if (wanted in plain) wanted.length else 0
                }

                place to score
            }.filter { (_, score) -> score > 0 }
            .maxWithOrNull(
                compareBy<Pair<SettingsPlace, Int>> { (_, score) -> score }
                    .thenBy { (place, _) -> place.topic == topic }
            )?.first
    }
}
