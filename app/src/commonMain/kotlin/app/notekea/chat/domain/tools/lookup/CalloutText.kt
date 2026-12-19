package app.notekea.chat.domain.tools.lookup

/**
 * A note's callouts as the model reads them: "> [!warning] Waiting" over "> Nothing starts…" becomes "Waiting: Nothing
 * starts…", a line of prose, since a model reads past the marks and says only the status a callout waits on.
 */
internal object CalloutText {
    /** [text] with each callout written as its title, a colon and its lines; other lines as they are. */
    fun plain(text: String): String {
        val lines = text.lines()
        val written = mutableListOf<String>()
        var index = 0

        while (index < lines.size) {
            val head = HEAD.matchEntire(input = lines[index])

            if (head == null) {
                written += lines[index]
                index++
                continue
            }

            val (kind, title) = head.destructured
            val body = mutableListOf<String>()
            index++

            while (isQuoted(lines = lines, index = index)) {
                body += lines[index].removePrefix(prefix = ">").trim()
                index++
            }

            written += lineOf(kind = kind, title = title, body = body)
        }

        return written.joinToString(separator = "\n")
    }

    private fun isQuoted(lines: List<String>, index: Int): Boolean =
        index < lines.size && lines[index].startsWith(prefix = ">")

    // Its title, or its kind when it has none, a colon and its lines.
    private fun lineOf(kind: String, title: String, body: List<String>): String {
        val kindName = kind.replaceFirstChar { it.uppercase() }
        val name = title.trim().ifEmpty { kindName }

        val text = body
            .filter { it.isNotEmpty() }
            .joinToString(separator = " ")

        return "$name: $text".trimEnd()
    }

    private val HEAD = Regex(pattern = ">\\s*\\[!(\\w+)][+-]?\\s*(.*)")
}
