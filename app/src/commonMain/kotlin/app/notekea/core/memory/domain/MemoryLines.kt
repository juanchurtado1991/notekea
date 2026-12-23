package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.PluralForms
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.nameKeyOf

/**
 * What of the memory a turn is given, without a model call: *How I like answers* and *About me* always, *Sources* in
 * web work, other lines only when a task word matches. At most [MOST_CHARS].
 */
object MemoryLines {
    const val MOST_CHARS = 1_500

    /** The step a turn shows for a line given because the task matched it. */
    const val MOVE = "memory"

    fun relevantTo(lines: List<MemoryLine>, task: String, isWeb: Boolean): List<MemoryLine> {
        val said = TextFolder
            .words(text = task)
            .flatMap { formsOf(it) }
            .toSet()

        val shared = sharedWordsOf(lines)
        val isComparable = lines.count { it.section !in ALWAYS } >= FEWEST_SHARING

        val picked = lines.filter { line ->
            when (line.section) {
                MemorySection.ANSWERS, MemorySection.ABOUT -> {
                    true
                }

                MemorySection.SOURCES -> {
                    isWeb
                }

                else -> {
                    isNamed(line, said, shared, isComparable)
                }
            }
        }

        val sizes = picked.runningFold(0) { total, line ->
            total + line.text.length + 1
        }

        return picked.filterIndexed { index, _ ->
            sizes[index + 1] <= MOST_CHARS
        }
    }

    /** The lines a task matched, those the turn shows it used. */
    fun matched(lines: List<MemoryLine>): List<MemoryLine> = lines.filter {
        it.section !in ALWAYS
    }

    /** Whether [text] holds each word of [said], in any order. */
    fun says(text: String, said: String): Boolean {
        val words = TextFolder.words(text).toSet()
        val wanted = TextFolder.words(said)
        return wanted.isNotEmpty() && wanted.all { it in words }
    }

    /** Whether the note link [link] ("Goals", "Work/Goals.md") leads to the note at [path], any case. */
    fun isLinkTo(link: String, path: String): Boolean {
        val wanted = nameKeyOf(RelativePath.withoutMarkdownExtension(link))
        val bare = nameKeyOf(RelativePath.withoutMarkdownExtension(path))
        return if ('/' in wanted) bare == wanted else bare.substringAfterLast('/') == wanted
    }

    /**
     * Whether the task's words [said] name [line]: a phrase it quotes, whole, or a folder it writes as code; a line
     * that quotes none, by any of its words but the [shared] ones. With too few lines to say which are shared, only by
     * its telling ones.
     */
    private fun isNamed(
        line: MemoryLine,
        said: Set<String>,
        shared: Set<String>,
        isComparable: Boolean
    ): Boolean {
        val quoted = line.quoted

        val isQuoted = quoted.any { phrase ->
            val words = TextFolder.words(phrase)
            words.isNotEmpty() && words.all { isSaid(it, said) }
        }

        val told = if (quoted.isEmpty()) {
            line.text
        } else {
            MarkdownPatterns.INLINE_CODE
                .findAll(line.text)
                .joinToString(" ") { it.groupValues[2] }
        }

        val words = if (isComparable) TextFolder.words(told, MIN_WORD) - shared else tellingOf(told)
        return isQuoted || words.any { isSaid(it, said) }
    }

    // The words of [text] a line says something with, told by their shape: as long as its words are on average, or
    // with a capital after its first. The words that only join others ("the", "con", "die") are shorter.
    private fun tellingOf(text: String): List<String> {
        val words = TextFolder.words(text, MIN_WORD)
        val average = words.map { it.length }.average()
        val names = LATER_NAME.findAll(text).flatMap { TextFolder.words(it.value, MIN_WORD) }
        return words.filter { it.length >= average } + names
    }

    // The words more than half of the memory's lines have ("go", "in"), which tell no line from another.
    private fun sharedWordsOf(lines: List<MemoryLine>): Set<String> = lines
        .flatMap { TextFolder.words(it.text).distinct() }
        .groupingBy { it }
        .eachCount()
        .filterValues { it >= FEWEST_SHARING && it * 2 > lines.size }
        .keys

    private fun isSaid(word: String, said: Set<String>): Boolean = formsOf(word).any { it in said }

    private fun formsOf(word: String): List<String> = PluralForms.of(word, MIN_WORD)

    private const val MIN_WORD = 3
    private const val FEWEST_SHARING = 3
    private val LATER_NAME = Regex("(?<=[\\p{L}\\p{N}][^\\p{L}\\p{N}]{1,4})\\p{Lu}[\\p{L}\\p{N}]*")

    private val ALWAYS = setOf(MemorySection.ANSWERS, MemorySection.ABOUT, MemorySection.SOURCES)
}
