package app.notekea.chat.domain.language

/**
 * The language the app's own lines of a reply are in, the one the model read the request in, so they match the reply it
 * writes. Its strings are those of the [tag]'s resources; a string they lack is shown in English.
 */
enum class ReplyLanguage(val tag: String) {
    ENGLISH("en"),
    SPANISH("es"),
    FRENCH("fr"),
    PORTUGUESE("pt"),
    GERMAN("de"),
    ITALIAN("it");

    companion object {
        /** The app's lines for a reply in [language], its English name ("Brazilian Portuguese"), or null, not told. */
        fun named(language: String?): ReplyLanguage {
            val words = language.orEmpty().uppercase().split(' ')
            return entries.firstOrNull { it.name in words } ?: ENGLISH
        }
    }
}
