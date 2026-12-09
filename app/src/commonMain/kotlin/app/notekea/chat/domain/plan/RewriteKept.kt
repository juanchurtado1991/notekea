package app.notekea.chat.domain.plan

/**
 * What a note written again must keep of its own as written (the developer's Arepas lost its picture, 2026-12-07):
 * its links and pictures, block ids, tags, addresses, and how many of its tasks are open and done.
 */
internal object RewriteKept {
    private val MARK = Regex(
        pattern = "!?\\[\\[[^\\]]+]]|!?\\[[^\\]]*]\\([^)]+\\)|\\^[\\w-]+$|(?<![\\w#&/])#[\\p{L}][\\p{L}\\d_/-]*|" +
            "https?://[^\\s)\\]>]+",
        option = RegexOption.MULTILINE
    )

    private val OPEN_TASK = Regex(pattern = "(?m)^\\s*[-*+] \\[ ]")
    private val DONE_TASK = Regex(pattern = "(?m)^\\s*[-*+] \\[[xX]]")
    private val FENCE = Regex(pattern = "^```[a-zA-Z]*\\n([\\s\\S]*?)\\n```$")

    fun isKept(written: String, body: String): Boolean {
        val isMarked = MARK.findAll(input = body).all {
            it.value in written
        }

        val isOpen = countOf(
            task = OPEN_TASK,
            text = body
        ) == countOf(task = OPEN_TASK, text = written)

        val isDone = countOf(
            task = DONE_TASK,
            text = body
        ) == countOf(task = DONE_TASK, text = written)

        return isMarked &&
            isOpen &&
            isDone
    }

    /**
     * [written] with the lines of [body] that are only links, pictures or tags put back at its end when it left them
     * out: the summary's `[[Dune]]` under its text was dropped from its table (the user suite, 2026-12-09).
     */
    fun restored(written: String, body: String): String {
        val missing = body
            .lines()
            .map { it.trim() }
            .filter { line ->
                val isMarks =
                    MARK.containsMatchIn(input = line) && MARK.replace(input = line, replacement = "").isBlank()

                isMarks && MARK.findAll(input = line).any { it.value !in written }
            }

        if (missing.isEmpty()) return written

        return written.trimEnd() + "\n\n" + missing.joinToString(separator = "\n")
    }

    private fun countOf(task: Regex, text: String): Int = task.findAll(input = text).count()

    /** [text] out of the one fence a small model may wrap it in, and trimmed. */
    fun unwrapped(text: String): String {
        val trimmed = text.trim()

        return FENCE
            .matchEntire(input = trimmed)
            ?.groupValues
            ?.get(1)
            ?.trim() ?: trimmed
    }
}
