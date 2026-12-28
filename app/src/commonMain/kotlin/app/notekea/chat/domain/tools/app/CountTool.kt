package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.actions.NamedFolders
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.change.ChangeMisuse
import app.notekea.chat.domain.tools.reading.TextOutline
import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * Counts notes, words or tasks in the vault, a folder, a tag or one note, so the model gets the number instead of
 * guessing it.
 */
class CountTool(private val noteTextCache: NoteTextCache) : ChatTool {
    override val name = NAME

    override val description =
        "what to count, ${COUNTED.joinToString()}, and where (a folder, a #tag or a note's name; the whole vault " +
            "when left out); you get the number. With $FIGURES, of is the property to sum (servings), or a word a " +
            "note writes with a figure many times (Spent, points); you get the sum, or every such line and their sum."

    override val arguments = listOf(
        ToolArgument(WHAT, options = COUNTED),
        ToolArgument(OF, false),
        ToolArgument(WHERE, false)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = listOf(WHAT, OF, WHERE)
        .map { call.text(it) }
        .filter { it.isNotEmpty() }
        .joinToString(" ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val what = call.text(WHAT)
        val written = call.text(WHERE)
        val shared = sharedFoldersSaid(written, context)
        if (shared != null) return ToolResult(shared)

        // A place the task does not write and the vault does not hold ("none" for "how many notes do I have?") is
        // left out: the whole vault is counted, as when no place is given.
        val isMadeUp = notesIn(where = written, context = context) == null &&
            !ChangeMisuse.isWritten(written, context.task.words)

        val where = if (isMadeUp) "" else written
        val place = where.ifEmpty { "the vault" }

        val notes = notesIn(
            where,
            context
        ) ?: return ToolResult("count: no folder, tag or note \"$where\".")

        val tasks = notes.flatMap { it.metadata.tasks }

        val count = when (what) {
            NOTES -> notes.size
            WORDS -> wordsIn(notes, context)
            TASKS -> return ToolResult(tasksOf(tasks, place))
            OPEN_TASKS -> tasks.count { !it.isDone }
            DONE_TASKS -> tasks.count { it.isDone }
            else -> return ToolResult(figuresOf(call.text(OF), place, notes, context))
        }

        return ToolResult("count: $count $what in $place.")
    }

    private suspend fun figuresOf(
        of: String,
        place: String,
        notes: List<NoteEntry>,
        context: ToolContext
    ): String {
        if (of.isEmpty()) return "count: say in $OF which property to sum, or the word the figures are written with."

        return summed(of, notes)
            ?: writtenOf(of, place, notes, context)
            ?: "count: no note there has a property \"$of\" or writes it."
    }

    private suspend fun writtenOf(
        what: String,
        place: String,
        notes: List<NoteEntry>,
        context: ToolContext
    ): String? {
        val vault = noteTextCache.textsOf(
            context.vaultPath,
            context.notes.filter { it.file.path.isMarkdown }
        )

        val texts = notes.mapNotNull { note ->
            vault[note.file.path]?.let { note.file.path.nameWithoutExtension to it.body }
        }

        return WrittenFigures.of(what, place, texts, context.task.text, vault.values.map { TextFolder.fold(it.body) })
    }

    private fun tasksOf(tasks: List<NoteTask>, place: String): String {
        val open = tasks.count { !it.isDone }
        return "count: ${tasks.size} tasks in $place: $open open, ${tasks.size - open} done."
    }

    // The notes [where] names: a tag's, one note, a folder's; all of them when it names nothing; null when unknown.
    private fun notesIn(where: String, context: ToolContext): List<NoteEntry>? {
        val all = context.lookedNotes
        if (where.isEmpty()) return all
        if (MarkdownSyntax.isTagWritten(where)) return all.filter { it.hasTag(where) }

        val folder = NamedFolders.holding(where, all).singleOrNull()

        val inFolder = folder
            ?.let { found ->
                all.filter { it.file.path.isWithin(found) }
            }.orEmpty()

        val note = context.lookedNamed(where)

        return when {
            inFolder.isNotEmpty() -> inFolder
            note != null -> all.filter { it.file.path == note }
            else -> null
        }
    }

    // A folder named by its last name that several folders have is asked, never counted with the others: "Web" added
    // up Projects/Web and Archive/Web (the code review of 2026-12-11).
    private fun sharedFoldersSaid(where: String, context: ToolContext): String? {
        val shared = NamedFolders.holding(where, context.lookedNotes)
        if (shared.size < 2) return null

        val paths = shared.joinToString { it.value }

        return "count: ${shared.size} folders are named \"$where\" ($paths). Call count with " +
            "the whole path of the one the task means, or with each when it means them all."
    }

    // "How many servings do all the recipes add up to": the property's numbers summed, each note's shown, so the
    // model neither reads every recipe nor adds them up itself (the loop's fifth run answered 10 and 4 for 16).
    private fun summed(property: String, notes: List<NoteEntry>): String? {
        val held = notes.mapNotNull { note ->
            note
                .metadata
                .propertyNamed(property.trim())
                ?.let { note.file.path.nameWithoutExtension to it.value }
        }

        val reader = FigureReader(held.flatMap { (_, value) -> value.texts }.joinToString("\n"))
        val read = held.map { (note, value) -> note to figureOf(value, reader) }
        val values = read.mapNotNull { (note, figure) -> figure?.let { note to it } }
        if (values.isEmpty()) return null

        val figures = values.map { it.second }
        val each = values.joinToString { (note, figure) -> "$note ${Arithmetic.written(figure.value)}" }

        val unread = read
            .filter { (_, figure) -> figure == null }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(prefix = " Not added, as what they hold is no figure: ", postfix = ".") { it.first }
            .orEmpty()

        val unclear = FigureSum.unclearOf(figures)?.let { " $it." }.orEmpty()

        return "count: $property sums ${FigureSum.of(figures)} over ${figures.size} notes ($each).$unread$unclear"
    }

    // A number of the properties is written one way, "1.250" for 1.25; a text is read as any other.
    private fun figureOf(value: PropertyValue, reader: FigureReader): Figure? = when (value) {
        is PropertyValue.Number -> value.text.toDoubleOrNull()?.let { Figure.of(value.text, it) }
        is PropertyValue.Text -> reader.wholeOf(value.text)
        else -> null
    }

    private suspend fun wordsIn(notes: List<NoteEntry>, context: ToolContext): Int = noteTextCache
        .textsOf(vaultPath = context.vaultPath, notes = notes)
        .values
        .sumOf { TextOutline.wordsIn(it.body) }

    companion object {
        const val NAME = "count"
        const val WHAT = "what"
        const val WHERE = "where"
        const val OF = "of"
        const val FIGURES = "figures"
        private const val NOTES = "notes"
        private const val WORDS = "words"
        private const val TASKS = "tasks"
        private const val OPEN_TASKS = "open tasks"
        private const val DONE_TASKS = "done tasks"
        private val COUNTED = listOf(NOTES, WORDS, TASKS, OPEN_TASKS, DONE_TASKS, FIGURES)
    }
}
