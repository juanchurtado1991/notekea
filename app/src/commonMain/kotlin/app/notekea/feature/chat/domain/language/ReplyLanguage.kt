package app.notekea.feature.chat.domain.language

enum class ReplyLanguage(val tag: String) {
    ENGLISH("en"),
    SPANISH("es"),
    FRENCH("fr"),
    PORTUGUESE("pt"),
    GERMAN("de"),
    ITALIAN("it");

    companion object {
        fun of(text: String): ReplyLanguage = named(SpokenLanguage.of(text))

        fun named(language: String?): ReplyLanguage = entries.firstOrNull { it.name.equals(language, true) } ?: ENGLISH
    }
}
