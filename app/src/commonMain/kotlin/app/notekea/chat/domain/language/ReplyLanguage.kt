package app.notekea.chat.domain.language

/**
 * The language the app's own lines of a reply are in: Spanish when [SpokenLanguage] tells the request is, so they
 * match the reply the model writes; anything else is English, the language of the app's strings.
 */
enum class ReplyLanguage {
    ENGLISH, SPANISH;

    companion object {
        private const val SPANISH_NAME = "Spanish"

        fun of(text: String): ReplyLanguage = named(language = SpokenLanguage.of(text = text))

        /** The app's lines for a reply in [language], a language [SpokenLanguage] named, or null. */
        fun named(language: String?): ReplyLanguage =
            if (language == SPANISH_NAME) SPANISH else ENGLISH
    }
}
