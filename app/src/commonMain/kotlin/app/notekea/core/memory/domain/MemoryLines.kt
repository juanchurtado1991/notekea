package app.notekea.core.memory.domain

import app.notekea.core.notes.domain.PluralForms
import app.notekea.core.notes.domain.TextFolder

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

        val picked = lines.filter { line ->
            when (line.section) {
                MemorySection.ANSWERS, MemorySection.ABOUT -> {
                    true
                }

                MemorySection.SOURCES -> {
                    isWeb
                }

                else -> {
                    keysOf(line = line).any {
                        it in said
                    }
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

    // What a line names, word by word: "Laura", "recipe", "cocina"; a plural is matched as its singular.
    private fun keysOf(line: MemoryLine): List<String> {
        val names = line.names

        val keys = if (names.isEmpty()) {
            keyWordsOf(line.text)
        } else {
            names.flatMap { nameKeysOf(it.said) }
        }

        return keys.flatMap { formsOf(it) }
    }

    /**
     * A one-word name whatever its length, the telling words of a longer one; the linked note's words are not the name.
     */
    private fun nameKeysOf(said: String): List<String> {
        val words = TextFolder.words(said)
        return if (words.size == 1) words else keyWordsOf(said)
    }

    private fun keyWordsOf(text: String): List<String> = TextFolder.words(text = text).filter {
        it.length >= MIN_WORD && it !in COMMON
    }

    private fun formsOf(word: String): List<String> = PluralForms.of(word, MIN_WORD)

    private const val MIN_WORD = 3

    private val ALWAYS = setOf(MemorySection.ANSWERS, MemorySection.ABOUT, MemorySection.SOURCES)

    // Words a line's text may hold that say nothing of what it names.
    private val COMMON = setOf(
        "the",
        "and",
        "are",
        "goes",
        "into",
        "with",
        "los",
        "las",
        "van",
        "son",
        "una",
        "para",
        "con",
        "del",
        "means",
        "tagged",
        "folder",
        "note",
        "notes",
        "nota",
        "notas",
        "carpeta"
    )
}
