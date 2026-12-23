package app.notekea.chat.domain.answer

import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * The properties of the notes a question names, as passages beside the index's, which reads a note's text but not its
 * frontmatter. A note is named by a word of its name, folder or properties, or [found] by the index for the question.
 */
internal object PropertyPassages {
    private const val MAX_PASSAGES = 8
    private const val MIN_WORD = 3
    private const val STEM = 4

    // Words are compared without accents, so "cafe" names "Café" and "dueño" is the "duen" above.

    // A list, as only names and properties are at hand: how many notes hold a word cannot tell a common one there, for
    // "what" is as rare in them as the name asked for.
    private val COMMON = foldedSetOf(
        "the",
        "and",
        "what",
        "which",
        "who",
        "whom",
        "did",
        "does",
        "how",
        "many",
        "much",
        "are",
        "was",
        "for",
        "with",
        "about",
        "have",
        "has",
        "that",
        "this",
        "from",
        "into",
        "when",
        "where",
        "why",
        "your",
        "you",
        "notes",
        "note",
        "que",
        "qué",
        "los",
        "las",
        "del",
        "con",
        "por",
        "para",
        "cuál",
        "cual",
        "cuáles",
        "cuántos",
        "cuántas",
        "cuanto",
        "quién",
        "quien",
        "cuándo",
        "dónde",
        "mis",
        "una",
        "uno",
        "este",
        "esta",
        "nota",
        "notas",
        "tengo"
    )

    fun of(
        question: String,
        notes: Collection<NoteEntry>,
        found: Set<RelativePath>
    ): List<AnswerSource> {
        val asked = wordsOf(text = question).filter {
            it !in COMMON
        }

        val isNamed = asked.isNotEmpty() || found.isNotEmpty()
        if (!isNamed) return emptyList()

        return notes
            .mapNotNull { note ->
                val properties = NoteProperties.of(note)
                if (properties.isEmpty()) return@mapNotNull null

                val named = wordsOf(
                    note.file.path.bare() + " " + properties.joinToString(" ")
                )

                val naming = asked.count { word ->
                    named.any {
                        it.take(n = STEM) == word.take(STEM)
                    }
                }

                val score = if (note.file.path in found) naming + 1 else naming

                (note to properties).takeIf { score > 0 }?.let {
                    it to score
                }
            }.sortedByDescending { it.second }
            .take(n = MAX_PASSAGES)
            .map { (named, _) ->
                val (note, properties) = named

                val text = "${note.file.path.nameWithoutExtension} — ${properties.joinToString("; ")}"

                AnswerSource(
                    0,
                    note.file.path,
                    emptyList(),
                    0 until 0,
                    text
                )
            }
    }

    private fun foldedSetOf(vararg words: String): Set<String> = words
        .map { TextFolder.fold(it) }
        .toSet()

    private fun wordsOf(text: String): List<String> = TextFolder.words(
        text,
        MIN_WORD
    )
}
