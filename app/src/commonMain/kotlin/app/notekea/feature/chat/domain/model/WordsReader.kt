package app.notekea.feature.chat.domain.model

interface WordsReader {
    /** "" when no words say a field, null when the words given are not the text's; null when the reply is unread. */
    suspend fun of(question: WordsQuestion, text: String): Map<String, String?>?
}
