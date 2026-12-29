package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.DistinctCalls
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/**
 * Figures from lines of the notes read, worked out by the app: the model names the lines that count and those left out
 * with why; an item whose figure its line does not write is refused. A figure is worth what its line writes, sign and
 * all, and what the tally does not count is said.
 */
class TallyTool(private val noteTextCache: NoteTextCache) :
    ChatTool,
    DistinctCalls {
    override val name = NAME

    override val description =
        "figures from lines of the notes you read, worked out by the app: ${FigureReason.TEXT}, how (sum, average, " +
            "count, product, " +
            "min, max or difference), items (each \"figure | the line it is on\", one for every line that counts), " +
            "left_out (each \"line | why it does not count\": refunded, paid, another year). Never add up yourself."

    override val arguments = listOf(
        ToolArgument(FigureReason.WHY, isReason = true),
        ToolArgument(HOW),
        ToolArgument(ITEMS, isList = true),
        ToolArgument(LEFT_OUT, false, true)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = "${call.text(HOW)} of ${call.list(ITEMS).size}"

    // Two sums of three lines are two calls, as is a tally made again with its figures put right.
    override suspend fun sameAs(call: ToolCall, context: ToolContext): String =
        "${call.text(HOW)} of ${call.list(name = ITEMS).joinToString(SEPARATOR)}"

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val how = Tally.entries.firstOrNull {
            it.written == call.text(HOW).lowercase()
        }
            ?: return ToolResult("tally: how is one of ${Tally.entries.joinToString { it.written }}.")

        val items = call.list(name = ITEMS).filter { it.isNotBlank() }
        if (items.isEmpty()) return ToolResult("tally: no items. Give each \"figure | line\".")

        // A total less another total asked as one difference of many figures would be worked out as the first less
        // all the rest.
        val isUnclear = how == Tally.DIFFERENCE && items.size > 2
        if (isUnclear) return ToolResult(UNCLEAR)

        val lines = linesOf(context)

        val checked = mutableListOf<Checked>()
        items.forEach { checked += checkedOf(it, lines, checked) }

        val refused = checked.filterIsInstance<Checked.Refused>()

        if (refused.isNotEmpty()) {
            return ToolResult(
                "tally: not worked out. ${refused.joinToString(" ") { it.problem }} Read " +
                    "the note each figure is in, then call tally again with the figure as that line writes it."
            )
        }

        val counted = checked.filterIsInstance<Checked.Counted>()
        val figures = counted.map { it.figure }
        val units = FigureSum.unitsOf(figures)

        if (how.isOfOneUnit && units.size > 1) {
            return ToolResult("tally: not worked out, the figures are in ${units.joinToString()}. Tally each apart.")
        }

        val worked = "tally ${how.written} of ${figures.size}: ${Arithmetic.written(how.of(figures.map { it.value }))}"

        val parts = listOf(
            worked,
            listed(COUNTED, counted.map { "${Arithmetic.written(it.figure.value)}: ${it.line}" }),
            listed(NOT_COUNTED, call.list(name = LEFT_OUT).filter { it.isNotBlank() }),
            FULL.takeIf { items.size == ToolRegistry.MOST_ITEMS }
        )

        return ToolResult(parts.filterNotNull().joinToString("\n"), worked = worked)
    }

    private fun listed(title: String, lines: List<String>): String? =
        if (lines.isEmpty()) null else lines.joinToString("\n", "$title:\n") { "- $it" }

    // The lines of every note the turn read; with none read yet, of every note the question is asked of, as a figure
    // may come from a search.
    private suspend fun linesOf(context: ToolContext): List<NoteLine> {
        val read = context.reads.read.toSet()

        val notes = context.looked.filter {
            it.file.path.isMarkdown && (read.isEmpty() || it.file.path in read)
        }

        val texts = noteTextCache.textsOf(vaultPath = context.vaultPath, notes = notes)

        return notes.flatMap { note ->
            val text = texts[note.file.path]?.body.orEmpty()
            val reader = FigureReader(text)

            val written = text
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { NoteLine(it, note.file.path.bare(), reader.allIn(it)) }

            written + propertiesOf(note)
        }
    }

    // The properties of [note], which `read` shows too. How they write a figure says nothing of how its text does.
    private fun propertiesOf(note: NoteEntry): List<NoteLine> {
        val (numbers, others) = note.metadata.properties.partition { it.value is PropertyValue.Number }
        val reader = FigureReader(others.joinToString("\n") { NoteProperties.lineOf(it) })

        return (numbers + others).map { property ->
            val line = NoteProperties.lineOf(property)
            val number = (property.value as? PropertyValue.Number)?.let { NoteProperties.figureOf(it) }
            NoteLine(line, note.file.path.bare(), number?.let { listOf(it) } ?: reader.allIn(line))
        }
    }

    // A line of a note read, with the note's name: an item may name the note, not the line's own words, as
    // "1.240 € | Pedido maderas octubre", its line a table row.
    private class NoteLine(
        val text: String,
        val note: String,
        val figures: List<Figure>
    )

    private sealed interface Checked {
        /** The [figure] of [line], as its note writes it: [place] says which of the lines and of its figures. */
        class Counted(
            val line: String,
            val figure: Figure,
            val place: Pair<Int, Int>
        ) : Checked

        class Refused(val problem: String) : Checked
    }

    // The item's figure, on the line of the notes that writes it and shares the most words with the item's line; a
    // line already counted only when no other is as close: the first line sharing "2026" is not the one counted, or
    // the paid sessions would be shown for the unpaid ones.
    private fun checkedOf(item: String, lines: List<NoteLine>, before: List<Checked>): Checked {
        val figure = item.substringBefore(SEPARATOR)

        val said = item.substringAfter(SEPARATOR, "")

        val amount = LineAmount.of(figure) ?: LineAmount.of(item)
            ?: return Checked.Refused("\"$item\" holds no figure.")

        val words = FrameWords.of(said)
        val used = before.filterIsInstance<Checked.Counted>().map { it.place }

        val (at, _) = lines
            .withIndex()
            .filter { (_, line) -> line.figures.any { isSame(it, amount) } }
            .map { (index, line) -> index to sharedOf(words, "${line.text} ${line.note}") }
            .filter { (_, shared) -> words.isEmpty() || shared > 0 }
            .maxWithOrNull(
                compareBy<Pair<Int, Int>> { (_, shared) -> shared }
                    .thenBy { (index, _) -> placesOf(amount, lines, index).any { it !in used } }
                    .thenByDescending { (index, _) -> index }
            )
            ?: return Checked.Refused("${amount.written} is not written on such a line of the notes read.")

        val line = lines[at]
        val places = placesOf(amount, lines, at)

        // A price written once and paid by several counts each time it is named.
        val place = places.firstOrNull { it !in used } ?: places.first()

        return Checked.Counted(line.text.take(LINE), line.figures[place.second], place)
    }

    // Where the line [at] writes [amount]: the line, and which of its figures.
    private fun placesOf(amount: Figure, lines: List<NoteLine>, at: Int): List<Pair<Int, Int>> = lines[at]
        .figures
        .withIndex()
        .filter { (_, figure) -> isSame(figure, amount) }
        .map { (index, _) -> at to index }

    // Whether [one], as its note writes it, may be [other], as the model wrote it: "1250" is "1.250", "45" is "-45".
    private fun isSame(one: Figure, other: Figure): Boolean =
        FigureValues.isAmong(one.written, FigureValues.readingsOf(other.written))

    private fun sharedOf(words: Set<String>, line: String): Int {
        val lineWords = FrameWords.of(line)

        return words.count { word ->
            lineWords.any { FrameWords.isAlike(word, it) }
        }
    }

    private enum class Tally(
        val written: String,
        // Whether it works out one figure of the kind of those it is given, which are then of one unit.
        val isOfOneUnit: Boolean = true
    ) {
        SUM("sum"),
        AVERAGE("average"),
        COUNT("count", false),
        PRODUCT("product", false),
        MIN("min"),
        MAX("max"),
        DIFFERENCE("difference");

        fun of(values: List<Double>): Double = when (this) {
            SUM -> {
                values.sum()
            }

            AVERAGE -> {
                values.average()
            }

            COUNT -> {
                values.size.toDouble()
            }

            PRODUCT -> {
                values.fold(1.0) { product, value ->
                    product * value
                }
            }

            MIN -> {
                values.min()
            }

            MAX -> {
                values.max()
            }

            DIFFERENCE -> {
                values.first() - values.drop(1).sum()
            }
        }
    }

    companion object {
        const val NAME = "tally"
        const val HOW = "how"
        const val ITEMS = "items"
        const val LEFT_OUT = "left_out"
        private const val SEPARATOR = "|"
        private const val COUNTED = "Counted"
        private const val NOT_COUNTED = "Left out"
        private const val UNCLEAR =
            "tally: not worked out, a difference is of two figures. For the sum of some less the sum of others, " +
                "call calculate with the whole expression: (a + b) - (c + d)."
        private const val FULL =
            "These are the ${ToolRegistry.MOST_ITEMS} lines one tally takes. If more count, tally the rest too, then " +
                "put both together with ${CalculateTool.NAME}."
        private const val LINE = 140
    }
}
