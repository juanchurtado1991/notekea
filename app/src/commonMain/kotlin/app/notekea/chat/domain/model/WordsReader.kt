package app.notekea.chat.domain.model

/** Which words of a text answer a [WordsQuestion], asked only when a rule needs them. */
interface WordsReader {
    /**
     * Each field's words as [text] writes them, "" when none of its words say it, null when those given are not its;
     * null when the reply is not read.
     */
    suspend fun of(question: WordsQuestion, text: String): Map<String, String?>?
}
