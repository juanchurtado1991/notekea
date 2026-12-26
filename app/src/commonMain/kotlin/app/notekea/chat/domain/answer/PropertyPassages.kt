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

    fun of(
        question: String,
        notes: Collection<NoteEntry>,
        found: Set<RelativePath>
    ): List<AnswerSource> {
        val described = notes.mapNotNull { note ->
            val properties = NoteProperties.of(note)
            if (properties.isEmpty()) return@mapNotNull null

            Described(
                note,
                properties,
                stemsOf(note.file.path.bare() + " " + properties.joinToString(" "))
            )
        }

        // A word counts less the more notes it names, so "what" never leaves out the one note asked for.
        val weights = stemsOf(question).associateWith { stem ->
            1.0 / described.count { stem in it.stems }.coerceAtLeast(1)
        }

        return described
            .map { one ->
                val naming = one.stems.sumOf { weights[it] ?: 0.0 }
                one to if (one.note.file.path in found) naming + 1 else naming
            }.filter { (_, score) -> score > 0 }
            .sortedByDescending { (_, score) -> score }
            .take(n = MAX_PASSAGES)
            .map { (one, _) ->
                val path = one.note.file.path
                val text = "${path.nameWithoutExtension} — ${one.properties.joinToString("; ")}"

                AnswerSource(
                    0,
                    path,
                    emptyList(),
                    0 until 0,
                    text
                )
            }
    }

    private class Described(
        val note: NoteEntry,
        val properties: List<String>,
        val stems: Set<String>
    )

    // Without accents, so "cafe" names "Café".
    private fun stemsOf(text: String): Set<String> = TextFolder
        .words(text, MIN_WORD)
        .map { it.take(STEM) }
        .toSet()
}
