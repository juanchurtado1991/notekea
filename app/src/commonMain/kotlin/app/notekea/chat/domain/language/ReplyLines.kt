package app.notekea.chat.domain.language

/** The lines the code writes in a reply, as the chat shows them in the reply's language. */
interface ReplyLines {
    /** Under memory lines kept at once: what will be remembered. */
    suspend fun remembered(lines: String, language: ReplyLanguage): String

    /** For a turn that found nothing in the notes. */
    suspend fun notFound(language: ReplyLanguage): String

    /** For a private person the web is not searched for. */
    suspend fun personWithheld(language: ReplyLanguage): String

    /** Over the notes or entries a request's words fit alike, for the person to choose one; [isCut]: more fit. */
    suspend fun whichOne(language: ReplyLanguage, isCut: Boolean): String
}
