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
import app.notekea.core.domain.figures.FigureValues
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
        "what to count (notes, words, tasks, open tasks or done tasks), or a property to sum (servings), or a " +
            "word a note writes with a figure many times (Spent, points), and where (a folder, a #tag or a " +
            "note's name; the whole vault when left out); you get the number, or every such line and their sum. " +
            "$ONLY: a word that picks some of those lines, written in them or in their heading (Tokyo)."

    override val arguments = listOf(
        ToolArgument(WHAT),
        ToolArgument(WHERE, false),
        ToolArgument(ONLY, false)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = listOf(WHAT, WHERE, ONLY)
        .map { call.text(it) }
        .filter { it.isNotEmpty() }
        .joinToString(" ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val what = call.text(WHAT).lowercase()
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

        // Matched as whole words: as a part of a word, a property named "keywords" would count as words and
        // "footnotes" as notes.
        val asked = TextFolder
            .words(what)
            .map { it.removeSuffix(PLURAL) }

        val count = when {
            "word" in asked -> wordsIn(notes, context)

            "open" in asked -> tasks.count { !it.isDone }

            "done" in asked -> tasks.count { it.isDone }

            // "completed tasks" were all of them: every count of tasks says how many are open and how many done.
            "task" in asked -> return ToolResult(tasksOf(tasks, place))

            "note" in asked -> notes.size

            else -> return ToolResult(
                summed(what, notes)
                    ?: writtenOf(what, place, call.text(ONLY), notes, context)
                    ?: "count: I count notes, words, tasks, open tasks or done tasks, sum a property, or add up " +
                    "the figures a word is written with; nothing there writes \"$what\"."
            )
        }

        return ToolResult("count: $count $what in $place.")
    }

    // Of all the lines together, the model is told how to have some of them: "how much did I spend in Kyoto" was
    // answered with every day's spending.
    private suspend fun writtenOf(
        what: String,
        place: String,
        only: String,
        notes: List<NoteEntry>,
        context: ToolContext
    ): String? {
        val texts = noteTextCache
            .textsOf(vaultPath = context.vaultPath, notes = notes)
            .map {
                it.key.nameWithoutExtension to it.value.body
            }

        return WrittenFigures.of(what, place, texts, only)?.let { if (only.isEmpty()) "$it\n$SOME" else it }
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
        val values = notes.mapNotNull { note ->
            note
                .metadata
                .propertyNamed(property.trim())
                ?.let { numberOf(it.value) }
                ?.let {
                    note.file.path.nameWithoutExtension to it
                }
        }

        if (values.isEmpty()) return null

        val total = Arithmetic.written(values.sumOf { it.second })
        val each = values.joinToString { "${it.first} ${Arithmetic.written(it.second)}" }

        return "count: $property sums $total over ${values.size} notes ($each)."
    }

    private fun numberOf(value: PropertyValue): Double? = when (value) {
        is PropertyValue.Number -> value.text
        is PropertyValue.Text -> value.text
        else -> null
    }?.trim()?.let { FigureValues.valueOf(it) }

    private suspend fun wordsIn(notes: List<NoteEntry>, context: ToolContext): Int = noteTextCache
        .textsOf(vaultPath = context.vaultPath, notes = notes)
        .values
        .sumOf { TextOutline.wordsIn(it.body) }

    companion object {
        const val NAME = "count"
        const val WHAT = "what"
        const val WHERE = "where"
        const val ONLY = "only"
        private const val SOME =
            "If the task asks for some of these lines alone, call count again with $ONLY: a word they or their " +
                "heading write."
        private const val PLURAL = "s"
    }
}
