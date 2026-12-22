package app.notekea.chat.domain.language

/** The headings the code writes in a note, in the language of the request it comes from ([ReplyLanguage]). */
internal object NoteHeadings {
    fun sources(request: String): String = when (ReplyLanguage.of(request)) {
        ReplyLanguage.ENGLISH, ReplyLanguage.FRENCH -> SOURCES_ENGLISH
        ReplyLanguage.SPANISH -> SOURCES_SPANISH
        ReplyLanguage.PORTUGUESE -> SOURCES_PORTUGUESE
        ReplyLanguage.GERMAN -> SOURCES_GERMAN
        ReplyLanguage.ITALIAN -> SOURCES_ITALIAN
    }

    fun notFromNotes(request: String): String = when (ReplyLanguage.of(request)) {
        ReplyLanguage.ENGLISH -> GENERAL_ENGLISH
        ReplyLanguage.SPANISH -> GENERAL_SPANISH
        ReplyLanguage.FRENCH -> GENERAL_FRENCH
        ReplyLanguage.PORTUGUESE -> GENERAL_PORTUGUESE
        ReplyLanguage.GERMAN -> GENERAL_GERMAN
        ReplyLanguage.ITALIAN -> GENERAL_ITALIAN
    }

    private const val SOURCES_ENGLISH = "Sources"
    private const val SOURCES_SPANISH = "Fuentes"
    private const val SOURCES_PORTUGUESE = "Fontes"
    private const val SOURCES_GERMAN = "Quellen"
    private const val SOURCES_ITALIAN = "Fonti"

    private const val GENERAL_ENGLISH = "Not from your notes"
    private const val GENERAL_SPANISH = "No viene de tus notas"
    private const val GENERAL_FRENCH = "Ne vient pas de vos notes"
    private const val GENERAL_PORTUGUESE = "Não vem das suas notas"
    private const val GENERAL_GERMAN = "Nicht aus deinen Notizen"
    private const val GENERAL_ITALIAN = "Non viene dalle tue note"
}
