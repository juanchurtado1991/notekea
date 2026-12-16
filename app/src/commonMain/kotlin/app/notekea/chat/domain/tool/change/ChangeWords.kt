package app.notekea.chat.domain.tool.change

/** What a request's own words say of a change, asked only when a tool is about to make it. */
interface ChangeWords {
    /** The tag the request names, as written; "" when it leaves the tag to the model. */
    suspend fun tag(): String

    /** What the request says of the new note. */
    suspend fun newNote(): NewNoteWords
}
