package app.notekea.chat.domain.tool.words

/** What a test says the words of a text are, a field after the other; "" for the questions it does not name. */
internal class SaidWords(private vararg val said: Pair<WordsQuestion, List<String>>) : WordsReader {
    override suspend fun of(question: WordsQuestion, text: String): Map<String, String> {
        val words = said.toMap()[question].orEmpty()

        return question
            .fields
            .mapIndexed { at, (name, _) ->
                name to words.getOrElse(index = at) { "" }
            }
            .toMap()
    }
}
