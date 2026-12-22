package app.notekea.chat.domain.language

/**
 * The language the app's own lines of a reply are in, the one [SpokenLanguage] tells of the request, so they match the
 * reply the model writes. Its strings are those of the [tag]'s resources; a string they lack is shown in English.
 */
enum class ReplyLanguage(val tag: String) {
    ENGLISH("en"),
    SPANISH("es"),
    FRENCH("fr"),
    PORTUGUESE("pt"),
    GERMAN("de"),
    ITALIAN("it");

    companion object {
        fun of(text: String): ReplyLanguage = named(SpokenLanguage.of(text))

        /** The app's lines for a reply in [language], as [SpokenLanguage] names it, or null when it could not tell. */
        fun named(language: String?): ReplyLanguage = entries.firstOrNull { it.name.equals(language, true) } ?: ENGLISH
    }
}
