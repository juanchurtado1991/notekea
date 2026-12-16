package app.notekea.chat.domain.tool.words

/**
 * A small question of a text, the person's or the model's: which of its own words say each of [fields], by name, in
 * whatever language it is written. [examples] are texts with the reply to each; [about] is what the text is.
 */
data class WordsQuestion(
    val fields: List<Pair<String, String>>,
    val examples: List<Pair<String, String>>,
    val about: String = REQUEST
) {
    val system: String =
        "You read what $about asks for, in whatever language it is written. Reply with JSON. Every field is the " +
            "message's own words, copied exactly as written and never translated, or \"\" when no words of it say " +
            "that.\n\n" + fields.joinToString(separator = "\n") { (name, meaning) -> "$name: $meaning" }

    val schema: String = "{\"type\":\"object\",\"properties\":{" +
        fields.joinToString(separator = ",") { (name, _) ->
            "\"$name\":{\"type\":\"string\",\"maxLength\":$MOST_CHARS}"
        } +
        "},\"required\":[" + fields.joinToString(separator = ",") { (name, _) -> "\"$name\"" } + "]}"

    companion object {
        /** The longest words copied. */
        const val MOST_CHARS = 120
        private const val REQUEST = "a person's message to their notes app"
    }
}
