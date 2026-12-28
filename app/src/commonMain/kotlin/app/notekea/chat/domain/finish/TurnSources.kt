package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.WholeWord
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.ComposedPlaces
import app.notekea.core.platform.composed

/**
 * The sources an answer of the loop is shown with: the passages its searches gave, the notes it read whole and those
 * whose lines came beside one read, only those of the notes the answer names, numbered in the order it names them (a
 * note read whole opens as its source); and the tables it found that it is from ([tablesOf]).
 */
internal object TurnSources {
    /**
     * The sources of [answer]: of one that names no note, the one it was asked about and read ([meant]), as "what do
     * you think of this trip?" may be answered with no word of the note's name.
     */
    fun of(
        answer: String,
        passages: List<AnswerSource>,
        read: List<RelativePath>,
        isShort: Boolean = false,
        related: Set<RelativePath> = emptySet(),
        meant: RelativePath? = null
    ): List<AnswerSource> {
        if (answer.isBlank()) return emptyList()

        val passed = passages.map { it.note }.toSet()

        val whole = (read + related)
            .filterNot {
                it in passed
            }.map {
                AnswerSource(
                    0,
                    it,
                    emptyList(),
                    IntRange.EMPTY,
                    ""
                )
            }

        val all = (passages + whole).distinctBy { it.note }

        val named = all
            .mapNotNull { source ->
                namedAt(answer, source.note.nameWithoutExtension)?.let {
                    it to source
                }
            }.sortedBy { it.first }
            .map { (_, source) -> source }

        // Asked short ("only yes or no"), it names none: the notes read for it are its sources.
        val shown = when {
            named.isNotEmpty() -> named
            isShort -> all.filter { it.note in read }
            else -> all.filter { it.note == meant }
        }

        return shown.mapIndexed { index, source -> source.copy(index + 1) }
    }

    /**
     * The tables of [tables] the answer is from, shown under it: those with a row whose note or text it names. The
     * tables of calls the turn corrected on the way ("books rated 4" before "books finished") are left out. Asked of
     * one note ([meant]), its tasks alone: "what is open for the Lisbon trip?" lists that note's, not the vault's.
     */
    fun tablesOf(
        answer: String,
        tables: List<FoundNotes>,
        meant: RelativePath? = null
    ): List<FoundNotes> = tables
        .map { table ->
            val (own, others) = table.rows.partition { it.note == meant }

            // An answer that tells of another note's task is of more than the one: "what else, besides the trip?".
            val isOfOne =
                table.isTasks &&
                    own.any { isFrom(answer, it) } &&
                    others.none { isQuoted(answer, it) }

            if (isOfOne) table.copy(rows = own) else table
        }.distinctBy { table ->
            if (table.isTasks && meant != null) table.rows else table
        }.filter { table ->
            table.rows.any { isFrom(answer, it) }
        }

    private fun isFrom(answer: String, row: FoundRow): Boolean {
        val isNamed = namedAt(answer, row.note.nameWithoutExtension) != null
        return isNamed || isQuoted(answer, row)
    }

    private fun isQuoted(answer: String, row: FoundRow): Boolean = row.cells.any {
        it.length >= MIN_CELL && answer.contains(it, true)
    }

    /**
     * The web pages read for an answer, each once, by its title alone: shown under it apart from the notes, so a
     * note's name is never given a page's address. None for no answer.
     */
    fun pagesOf(answer: String, read: List<ReadPage>): List<ReadPage> {
        if (answer.isBlank()) return emptyList()
        return read.distinctBy { it.address }.map { it.copy(text = it.title) }
    }

    // A cell shorter than this ("4", "yes") is in many answers that are not from it.
    private const val MIN_CELL = 4

    /** Where [answer] first names the note [name] as a whole word: "Art" is not named by "start". */
    fun namedAt(answer: String, name: String): Int? {
        val composed = ComposedPlaces(answer)
        val named = WholeWord.of(name.composed(), true).find(composed.text) ?: return null
        return composed.placeOf(named.range).first
    }
}
