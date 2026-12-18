package app.notekea.chat.domain.tool.change

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.notes.domain.TextFolder

/**
 * Text added to a note under the one heading of it the person's words name, as the app places text that starts with a
 * heading the note has: "agenda: go over the inspector panel" was appended with no heading, and landed under the
 * meeting note's Decisions (held-out 20, 2026-12-17). The headings are the note's own, so any language names them.
 */
internal object SectionNamed {
    // An ATX heading, as the app places text under one: closing #s only after a space, so "## C#" is not "## C".
    private val ATX = Regex(pattern = "^ {0,3}(#{1,6})[ \\t]+(.+?)(?:[ \\t]+#+)?[ \\t]*$")
    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")

    /**
     * [text] headed by the one heading of [note] whose words [said] writes whole, accents and case aside; as it is
     * when it has a heading of its own, or when [said] names none of the note's headings, or more than one.
     */
    fun headed(text: String, note: String, said: String): String {
        val hasHeading = text.lines().any { ATX.matches(input = it) }
        if (hasHeading || text.isBlank()) return text

        // The words that ask, without the text they give: "add: discuss the decisions" names no section.
        val given = TextFolder.fold(text = text.trim())
        val asking = TextFolder.fold(text = said).replace(oldValue = given, newValue = " ")
        val words = wordsOf(text = asking)

        val headings = headingsOf(note = note)

        val named = headings.filter { heading ->
            val title = wordsOf(text = TextFolder.fold(text = titleOf(line = heading)))
            title.isNotEmpty() && words.windowed(size = title.size).any { it == title }
        }

        val heading = named.singleOrNull() ?: return text
        // A section that runs to the note's end, as the title's does, already holds text added at the end:
        // "# Reading list" was written again over the books added to it (fresh-web 6, 2026-12-17).
        val level = levelOf(line = heading)
        val later = headings.drop(n = headings.indexOf(element = heading) + 1)

        val isLast = later.none { line ->
            levelOf(line = line) <= level
        }

        if (isLast) return text

        return heading.trim() + "\n" + text.trim()
    }

    private fun levelOf(line: String): Int = ATX
        .matchEntire(input = line)
        ?.groupValues
        ?.get(index = 1)
        ?.length ?: 0

    // The note's ATX heading lines, as it writes them, never one in code.
    private fun headingsOf(note: String): List<String> {
        val fences = FenceTracker()

        return note.lines().filter { line ->
            val isCode = fences.read(text = line)
            !isCode && ATX.matches(input = line)
        }
    }

    private fun titleOf(line: String): String = ATX
        .matchEntire(input = line)
        ?.groupValues
        ?.get(index = 2)
        .orEmpty()

    private fun wordsOf(text: String): List<String> = WORD
        .findAll(input = text)
        .map { it.value }
        .toList()
}
