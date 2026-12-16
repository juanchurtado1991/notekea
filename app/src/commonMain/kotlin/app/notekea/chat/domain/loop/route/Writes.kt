package app.notekea.chat.domain.loop.route

/** What a request asks written in the person's notes, as the router's model says it, in whatever language. */
enum class Writes(val written: String) {
    /** Only an answer. */
    NOTHING(written = "nothing"),

    /** A new note, or a page or an answer kept as one. */
    NEW_NOTE(written = "new"),

    /** Something added to a note there is, or changed in it. */
    IN_A_NOTE(written = "into")
}
