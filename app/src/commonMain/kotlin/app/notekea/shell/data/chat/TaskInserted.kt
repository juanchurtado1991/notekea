package app.notekea.shell.data.chat

import app.notekea.core.domain.markdown.FenceTracker

/**
 * A note's text with a task added after its last task, where its list is, in the note's own line endings; at its end
 * ([AppendedText]) when it has no task outside a code block.
 */
internal object TaskInserted {
    private val TASK = Regex(pattern = "^\\s*(?:>\\s*)*[-*+]\\s\\[[ xX]]\\s")
    private val LINE_END = Regex(pattern = "\\r?\\n")

    fun of(before: String, added: String): String {
        val end = if ("\r\n" in before) "\r\n" else "\n"
        val lines = before.split(regex = LINE_END)

        val last = lastTaskOf(lines = lines) ?: return AppendedText.of(
            before = before,
            added = added
        )

        val task = added.trim().replace(regex = LINE_END, replacement = end)
        val kept = lines.take(n = last + 1) + task + lines.drop(n = last + 1)
        return kept.joinToString(separator = end)
    }

    // The index of the last task line outside a code block; null when the note has none.
    private fun lastTaskOf(lines: List<String>): Int? {
        val fences = FenceTracker()
        var last: Int? = null

        lines.forEachIndexed { index, line ->
            val wasOpen = fences.isOpen
            fences.read(text = line)

            val isTask =
                !wasOpen &&
                    !fences.isOpen &&
                    TASK.containsMatchIn(input = line)

            if (isTask) last = index
        }

        return last
    }
}
