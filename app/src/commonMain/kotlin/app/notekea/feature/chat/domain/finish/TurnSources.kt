package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.WholeWord
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.text.ComposedPlaces
import app.notekea.core.common.text.composed
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.writing.ReadPage

internal object TurnSources {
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

        val shown = when {
            named.isNotEmpty() -> named
            isShort -> all.filter { it.note in read }
            else -> all.filter { it.note == meant }
        }

        return shown.mapIndexed { index, source -> source.copy(index + 1) }
    }

    fun tablesOf(
        answer: String,
        tables: List<FoundNotes>,
        meant: RelativePath? = null
    ): List<FoundNotes> = tables
        .map { table ->
            val (own, others) = table.rows.partition { it.note == meant }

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

    fun pagesOf(answer: String, read: List<ReadPage>): List<ReadPage> {
        if (answer.isBlank()) return emptyList()
        return read.distinctBy { it.address }.map { it.copy(text = it.title) }
    }

    private const val MIN_CELL = 4

    fun namedAt(answer: String, name: String): Int? {
        val composed = ComposedPlaces(answer)
        val named = WholeWord.of(name.composed(), true).find(composed.text) ?: return null
        return composed.placeOf(named.range).first
    }
}
