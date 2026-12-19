package app.notekea.chat.domain.writing

/**
 * One short line added to a note that ends in a list is written as its next item, the page it is from linked in it: a
 * book added to a list of books went under it as a paragraph of its own (the second batch's web, 2026-12-16).
 */
internal object ListedLine {
    private val ITEM = Regex(pattern = "^(?:[-*+]|\\d+[.)])\\s.*\\S")
    private val NUMBERED = Regex(pattern = "^(\\d+)([.)]\\s+)")
    private val LINK = Regex(pattern = "^\\[[^\\]]+]\\(https?://\\S+\\)$")

    // Words, bold or not, a link or a quoted title: never a heading, a table's row, a picture, a tag nor a callout.
    private val WORDS = Regex(pattern = "^(?:\\*\\*|\\[|[\"“«¿¡])*[\\p{L}\\p{N}].*")

    private val BOX = Regex(pattern = "\\[.]\\s+")
    private val ENDED = Regex(pattern = "(\\d{4}-\\d{2}-\\d{2}|\\^[\\w-]+)$")

    private val BULLET = Regex(pattern = "^[-*+]\\s+(?!\\[.]\\s)\\S.*")
    private val LINKED_BOX = Regex(pattern = "^[-*+]\\s+\\[.]\\s+\\[.*")

    private const val ITEMS = 2
    private const val MOST = 160

    /** [text] as it goes at the end of [body]: an item when [body] ends in a list of them, else as it is. */
    fun of(text: String, body: String): String = boxedOf(
        text = text,
        body = body
    ) ?: itemOf(text = text, body = body)

    // Bullets under a list of links with boxes take its open box: three books went to a reading list as plain bullets
    // under "- [ ] [[Dune]]" (the first batch's web 6, 2026-12-16). Null when [text] or [body] is anything else.
    private fun boxedOf(text: String, body: String): String? {
        val lines = text.trim().lines()

        val last = body
            .lines()
            .filter { it.isNotBlank() }
            .takeLast(n = ITEMS)

        // A sentence is a remark, never one more thing of the list: "- Ana recommended it." is no task.
        val isBullets = lines.all {
            BULLET.matches(input = it) &&
                it.length <= MOST &&
                !it.trimEnd().endsWith(char = '.')
        }

        val isBoxes = last.size == ITEMS && last.all {
            LINKED_BOX.matches(input = it)
        }

        if (!isBullets || !isBoxes) return null

        return lines.joinToString(separator = "\n") {
            marksAfter(item = last.last()) + it.drop(n = 2).trim()
        }
    }

    private fun itemOf(text: String, body: String): String {
        val lines = text.lines().filter { it.isNotBlank() }
        val line = lines.firstOrNull()?.trim().orEmpty()
        val link = lines.getOrNull(index = 1)?.trim()

        val isOne = lines.size == 1 || (
            lines.size == 2 &&
                link != null &&
                LINK.matches(input = link)
            )

        val last = body
            .lines()
            .filter { it.isNotBlank() }
            .takeLast(n = ITEMS)

        val isList = last.size == ITEMS && last.all { ITEM.matches(input = it) }

        val isItem = ITEM.matches(input = line)
        val isShort = line.length <= MOST && (isItem || WORDS.matches(input = line))

        if (!isOne ||
            !isList ||
            !isShort
        ) {
            return text
        }

        // A sentence that ends as none of the list's items does is a paragraph of its own.
        val isSentence = line.endsWith(char = '.') && !last.last().trimEnd().endsWith(char = '.')
        if (isSentence && !isItem) return text

        // After a task's date or a block's id the link would cut it off.
        if (link != null && ENDED.containsMatchIn(input = line)) return text

        val marks = if (isItem) "" else marksAfter(item = last.last())
        val cited = if (link == null) "" else " ($link)"
        return marks + line + cited
    }

    // The marks of the item after [item]: the next number, and an open box only in a list of links ("- [x] [[Dune]]"):
    // "the hotel is Hotel Baixa" under two tasks is no task of its own.
    private fun marksAfter(item: String): String {
        val marks = LineEdit.marksOf(line = item)
        val isLinked = LineEdit.textOf(line = item).startsWith(prefix = "[")

        return NUMBERED
            .replace(input = marks) { found ->
                "${nextOf(number = found.groupValues[1])}${found.groupValues[2]}"
            }
            .replace(
                regex = BOX,
                replacement = if (isLinked) "[ ] " else ""
            )
    }

    // The number after [number], counted on its digits: one of ten digits or more threw as no Int while an append
    // was composed (the review of 2026-12-19, T11).
    private fun nextOf(number: String): String {
        val digits = number.toCharArray()
        val nines = digits.takeLastWhile { it == '9' }.size
        val at = digits.size - nines - 1
        for (index in at + 1..digits.lastIndex) digits[index] = '0'
        if (at < 0) return "1" + digits.concatToString()
        digits[at] = digits[at] + 1
        return digits.concatToString()
    }
}
