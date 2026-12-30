package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.figures.Figure
import app.notekea.core.common.figures.FigureReader
import app.notekea.core.common.figures.FigureValues
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.frame.FrameWords
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.DistinctCalls
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.ToolResult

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

    // Items are part of identity: two sums, or a corrected tally, are different calls.
    override suspend fun sameAs(call: ToolCall, context: ToolContext): String =
        "${call.text(HOW)} of ${call.list(name = ITEMS).joinToString(SEPARATOR)}"

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val how = Tally.entries.firstOrNull {
            it.written == call.text(HOW).lowercase()
        }
            ?: return ToolResult("tally: how is one of ${Tally.entries.joinToString { it.written }}.")

        val items = call.list(name = ITEMS).filter { it.isNotBlank() }
        if (items.isEmpty()) return ToolResult("tally: no items. Give each \"figure | line\".")

        // A difference of many figures would be computed as the first less all the rest.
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

        return ToolResult(
            parts.filterNotNull().joinToString("\n"),
            worked = worked,
            assumed = if (how == Tally.COUNT) emptyList() else Arithmetic.assumedIn(figures)
        )
    }

    private fun listed(title: String, lines: List<String>): String? =
        if (lines.isEmpty()) null else lines.joinToString("\n", "$title:\n") { "- $it" }

    private suspend fun linesOf(context: ToolContext): List<NoteLine> {
        val read = context.reads.read.toSet()

        val notes = context.looked.filter {
            it.file.path.isMarkdown && (read.isEmpty() || it.file.path in read)
        }

        return noteTextCache
            .textsOf(vaultPath = context.vaultPath, notes = notes)
            .flatMap { (path, text) ->
                val reader = FigureReader(text.body)

                text
                    .body
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { NoteLine(it, path.bare(), reader.allIn(it)) }
            }
    }

    private class NoteLine(
        val text: String,
        val note: String,
        val figures: List<Figure>
    )

    private sealed interface Checked {
        class Counted(
            val line: String,
            val figure: Figure,
            val place: Pair<Int, Int>
        ) : Checked

        class Refused(val problem: String) : Checked
    }

    // A line already counted is reused only if no other is as close, or paid items are shown for unpaid ones.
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

        val place = places.firstOrNull { it !in used } ?: places.first()

        return Checked.Counted(line.text.take(LINE), line.figures[place.second], place)
    }

    private fun placesOf(amount: Figure, lines: List<NoteLine>, at: Int): List<Pair<Int, Int>> = lines[at]
        .figures
        .withIndex()
        .filter { (_, figure) -> isSame(figure, amount) }
        .map { (index, _) -> at to index }

    private fun isSame(one: Figure, other: Figure): Boolean =
        FigureValues.isAmong(one.written, FigureValues.readingsOf(other.written))

    private fun sharedOf(words: Set<String>, line: String): Int {
        val lineWords = FrameWords.of(line)

        return words.count { word ->
            lineWords.any { FrameWords.isAlike(word, it) }
        }
    }

    private enum class Tally(val written: String, val isOfOneUnit: Boolean = true) {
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
