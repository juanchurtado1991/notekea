package app.notekea.chat.domain.prompt

/** The code of an answer, fenced blocks and `inline` spans: what it quotes, never a citation or a reply of its own. */
object CodeSpans {
    // A fence the answer left open, as a stopped answer does, runs to its end.
    private val CODE = Regex(pattern = "```[\\s\\S]*?(```|$)|`[^`\n]*`")

    /** Where [text]'s code stands. */
    fun rangesOf(text: String): List<IntRange> = CODE
        .findAll(input = text)
        .map { it.range }
        .toList()

    /** [text] without its code. */
    fun withoutCode(text: String): String = text.replace(regex = CODE, replacement = "")
}
