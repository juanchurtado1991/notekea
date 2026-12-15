package app.notekea.chat.domain.agent

import app.notekea.core.notes.domain.RelativePath

/**
 * An answer's items of notes read that the conclusion tells nothing of: asked for every meeting note, the 12B gave
 * Notekea launch an item, read as Kickoff links it, which its conclusion left out (suite 25, batches 20z and 21a).
 */
internal object AnswerItems {
    /** [answer] without the items, and the lines under them, that lead with a note of [read] the [conclusion] skips. */
    fun kept(answer: String, conclusion: String, read: List<RelativePath>): String {
        val told = conclusion.replace(regex = LINK, replacement = "").lowercase()

        val skipped = read
            .map { it.nameWithoutExtension }
            .filterNot { isTold(name = it, told = told) }

        val isAllTold = skipped.isEmpty() || conclusion.isBlank()
        if (isAllTold) return answer

        val kept = mutableListOf<String>()
        var isDropping = false

        for (line in answer.lines()) {
            val isItem = ITEM.containsMatchIn(input = line)

            val isOutside = line.isBlank() || !line.startsWith(prefix = " ")

            if (isItem) {
                isDropping = skipped.any { isLedBy(line = line, name = it) }
            } else if (isOutside) {
                isDropping = false
            }

            if (!isDropping) kept += line
        }

        return kept.joinToString(separator = "\n")
    }

    // Every word of the note's name past its digits is in the conclusion: "Kickoff (2026-10-21)" tells of the note
    // 2026-10-21 Kickoff; a link alone tells of none.
    private fun isTold(name: String, told: String): Boolean {
        val words = WORD
            .findAll(input = name.lowercase())
            .map { it.value }
            .toList()

        return words.isNotEmpty() && words.all { it in told }
    }

    // The item names the note first, bold or before a colon: "8. **Notekea launch**: …", "- Notekea launch: …".
    private fun isLedBy(line: String, name: String): Boolean {
        val lead = line
            .replace(regex = ITEM, replacement = "")
            .replace(oldValue = "*", newValue = "")
            .trimStart()

        val isNamed = lead.startsWith(prefix = name, ignoreCase = true)
        return isNamed && lead.drop(n = name.length).trimStart().startsWith(prefix = ":")
    }

    private val ITEM = Regex(pattern = "^(?:\\d+[.)]|[-*+])\\s+")
    private val WORD = Regex(pattern = "\\p{L}{3,}")
    private val LINK = Regex(pattern = "\\[\\[[^\\]]*]]")
}
