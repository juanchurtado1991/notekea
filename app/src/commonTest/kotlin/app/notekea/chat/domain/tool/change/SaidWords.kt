package app.notekea.chat.domain.tool.change

/** What a test says the request's words are, in place of the model's reading of them. */
class SaidWords(
    private val tag: String = "",
    private val template: String = "",
    private val holds: String = ""
) : ChangeWords {
    override suspend fun tag(): String = tag

    override suspend fun newNote(): NewNoteWords = NewNoteWords(template = template, holds = holds)
}
