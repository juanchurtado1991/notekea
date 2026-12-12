package app.notekea.shell.data.chat

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * A note's text with text added at its end, in its own line endings, never inside a code block left open; a part
 * headed as one of its sections goes at that section's end, its heading not written twice (held-out 20, 2026-12-12).
 */
internal object AppendedText {
    private const val FENCE = "```"
    private val LINE_END = Regex(pattern = "\\r?\\n")
    private val LIST_ITEM = Regex(pattern = "^\\s*(?:>\\s*)*(?:[-*+]|\\d+[.)])\\s")
    private val HEADING = Regex(pattern = "^(#{1,6})\\s+(.+?)\\s*#*$")

    // The empty list items a template leaves under a heading for what is written there.
    private val EMPTY_ITEMS = setOf("-", "*", "+", "- [ ]")

    fun of(before: String, added: String): String {
        val parts = partsOf(text = added.trim())
        var text = before
        val rest = mutableListOf<String>()

        parts.forEach { part ->
            text = under(before = text, part = part) ?: text.also { rest += part }
        }

        if (rest.size == parts.size) return atEnd(before = before, added = added)
        if (rest.isEmpty()) return text

        return atEnd(
            before = text,
            added = rest.joinToString(separator = "\n\n")
        )
    }

    // The added text cut where each heading begins a part; what comes before the first is a part of its own.
    private fun partsOf(text: String): List<String> {
        val parts = mutableListOf<MutableList<String>>()

        text.lines().forEach { line ->
            val isNewPart = parts.isEmpty() || levelOf(line = line) != null
            if (isNewPart) parts += mutableListOf<String>()
            parts.last() += line
        }

        return parts.map { it.joinToString(separator = "\n").trim() }.filter { it.isNotEmpty() }
    }

    // [before] with [part]'s body at the end of the section its heading names, before the next heading of its level
    // or above, an empty item a template left there taken by it; null when the part has no heading the note has.
    private fun under(before: String, part: String): String? {
        val heading = part.lineSequence().first()
        val level = levelOf(line = heading) ?: return null
        val body = part.substringAfter(delimiter = "\n", missingDelimiterValue = "").trim()
        if (body.isEmpty()) return null

        val end = if ("\r\n" in before) "\r\n" else "\n"
        val lines = before.split(end)
        val fences = FenceTracker()

        val start = lines.indexOfFirst { line ->
            val isCode = fences.read(text = line)

            !isCode &&
                levelOf(line = line) == level &&
                titleOf(line = line).equals(other = titleOf(line = heading), ignoreCase = true)
        }

        if (start < 0) return null

        val next = (start + 1 until lines.size).firstOrNull { index ->
            levelOf(line = lines[index])?.let { it <= level } == true
        } ?: lines.size

        val section = lines
            .subList(fromIndex = 0, toIndex = next)
            .dropLastWhile {
                it.isBlank() || it.trim() in EMPTY_ITEMS
            }
            .joinToString(separator = end)

        val written = atEnd(before = section, added = body).trimEnd()

        val rest = lines
            .subList(fromIndex = next, toIndex = lines.size)
            .joinToString(separator = end)
            .trim()

        return if (rest.isEmpty()) written + end else written + end + end + rest + end
    }

    private fun levelOf(line: String): Int? = HEADING
        .matchEntire(input = line.trim())
        ?.groupValues
        ?.get(index = 1)
        ?.length

    private fun titleOf(line: String): String? = HEADING
        .matchEntire(input = line.trim())
        ?.groupValues
        ?.get(index = 2)

    private fun atEnd(before: String, added: String): String {
        // A line feed alone in a CRLF note left its tasks unable to be ticked.
        val end = if ("\r\n" in before) "\r\n" else "\n"

        val text = added.trim().replace(regex = LINE_END, replacement = end)

        if (before.isBlank()) return text + end

        val kept = before.trimEnd()

        val last = kept.lines().last()

        val fence = openFenceOf(text = kept)

        // A list item under a list joins it; any other text after one would continue its last item.
        val isListed =
            LIST_ITEM.containsMatchIn(input = last) && LIST_ITEM.containsMatchIn(input = text)

        val gap = when {
            fence != null -> end + fence + end + end
            isListed -> end
            else -> end + end
        }

        return kept + gap + text + end
    }

    // The fence that opened a code block still open at the text's end, to close it with; null when none is.
    private fun openFenceOf(text: String): String? {
        val fences = FenceTracker()
        var opened: String? = null

        text.lines().forEach { line ->
            val wasOpen = fences.isOpen
            fences.read(text = line)

            if (!wasOpen && fences.isOpen) {
                opened = MarkdownSyntax
                    .FENCE_LINE
                    .find(input = line.trimStart(' ', '>'))
                    ?.groupValues
                    ?.get(index = 1)
            }
        }

        if (!fences.isOpen) return null

        return opened ?: FENCE
    }
}
