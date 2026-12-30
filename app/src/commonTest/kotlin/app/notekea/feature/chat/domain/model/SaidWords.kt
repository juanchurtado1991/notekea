package app.notekea.feature.chat.domain.model

internal class SaidWords(private vararg val said: Pair<WordsQuestion, List<String>>) : WordsReader {
    override suspend fun of(question: WordsQuestion, text: String): Map<String, String> {
        val words = said.toMap()[question].orEmpty()

        return question
            .fields
            .mapIndexed { at, (name, _) ->
                name to words.getOrElse(at) { "" }
            }.toMap()
    }
}
