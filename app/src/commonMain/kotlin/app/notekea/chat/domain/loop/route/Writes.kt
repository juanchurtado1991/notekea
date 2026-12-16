package app.notekea.chat.domain.loop.route

/** What a request asks written in the person's notes ([Asked.writes]). */
enum class Writes {
    /** Only an answer. */
    NOTHING,

    /** A new note, or a page or an answer kept as one. */
    NEW_NOTE,

    /** Something added to a note there is, or changed in it. */
    IN_A_NOTE
}
