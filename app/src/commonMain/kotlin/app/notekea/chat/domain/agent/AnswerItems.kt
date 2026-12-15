package app.notekea.chat.domain.agent

import app.notekea.core.notes.domain.RelativePath

/**
 * An answer's items of notes read only because another linked them, which the conclusion tells nothing of: asked for
 * every meeting note, the 12B gave Notekea launch an item, read as Kickoff links it (suite 25, batch 20z).
 */
internal object AnswerItems {
    /** [answer] without the items, and the lines under them, that lead with one of [linked] the [conclusion] skips. */
    fun kept(answer: String, conclusion: String, linked: List<RelativePath>): String {
        val told = conclusion.replace(regex = LINK, replacement = "").lowercase()

        val skipped = linked
            .map { it.nameWithoutExtension }
            .filterNot { name ->
                name.lowercase() in told
            }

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
    private val LINK = Regex(pattern = "\\[\\[[^\\]]*]]")
}
