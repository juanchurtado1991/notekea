package app.notekea.chat.domain.tools.app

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
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * Notes, words or tasks counted by the app, in the vault, a folder, a tag or one note: asked how many, the model
 * gets the number and does not guess it (`docs/agent-loop.md`, step 4).
 */
class CountTool(private val noteTextCache: NoteTextCache) : ChatTool {
    override val name = NAME

    override val description =
        "what to count (notes, words, tasks, open tasks or done tasks), or a property to sum (servings), or a " +
            "word a note writes with a figure many times (Spent, points), and where (a folder, a #tag or a " +
            "note's name; the whole vault when left out); you get the number, or every such line and their sum."

    override val arguments = listOf(
        ToolArgument(name = WHAT),
        ToolArgument(name = WHERE, isRequired = false)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = "${call.text(name = WHAT)} ${call.text(name = WHERE)}".trim()

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val what = call.text(name = WHAT).lowercase()
        val written = call.text(name = WHERE)
        val shared = sharedFoldersSaid(where = written, context = context)
        if (shared != null) return ToolResult(forModel = shared)

        // A place the task does not write and the vault does not hold ("none" for "how many notes do I have?") is
        // left out: the whole vault is counted, as when no place is given.
        val isMadeUp = notesIn(where = written, context = context) == null &&
            !ChangeMisuse.isWritten(value = written, task = context.task)

        val where = if (isMadeUp) "" else written
        val place = where.ifEmpty { "the vault" }

        val notes = notesIn(
            where = where,
            context = context
        ) ?: return ToolResult(forModel = "count: no folder, tag or note \"$where\".")

        val tasks = notes.flatMap { it.metadata.tasks }

        // Matched as whole words: as a part of a word, a property named "keywords" would count as words and
        // "footnotes" as notes.
        val asked = what
            .split(regex = NOT_WORD)
            .map { it.removeSuffix(suffix = PLURAL) }

        val count = when {
            "word" in asked -> wordsIn(notes = notes, context = context)

            "open" in asked -> tasks.count { !it.isDone }

            "done" in asked -> tasks.count { it.isDone }

            // "completed tasks" were all of them: every count of tasks says how many are open and how many done.
            "task" in asked -> return ToolResult(forModel = tasksOf(tasks = tasks, place = place))

            "note" in asked -> notes.size

            else -> return ToolResult(
                forModel = summed(property = what, notes = notes) ?: WrittenFigures.of(
                    word = what,
                    place = place,
                    texts = noteTextCache
                        .textsOf(vaultPath = context.vaultPath, notes = notes)
                        .map {
                            it.key.nameWithoutExtension to it.value.body
                        },
                    task = context.task
                ) ?: "count: I count notes, words, tasks, open tasks or done tasks, sum a property, or add up " +
                    "the figures a word is written with; nothing there writes \"$what\"."
            )
        }

        return ToolResult(forModel = "count: $count $what in $place.")
    }

    private fun tasksOf(tasks: List<NoteTask>, place: String): String {
        val open = tasks.count { !it.isDone }
        return "count: ${tasks.size} tasks in $place: $open open, ${tasks.size - open} done."
    }

    // The notes [where] names: a tag's, one note, a folder's; all of them when it names nothing; null when unknown.
    private fun notesIn(where: String, context: ToolContext): List<NoteEntry>? {
        val all = context.looked.filter { it.file.path.isMarkdown }
        if (where.isEmpty()) return all
        if (MarkdownSyntax.isTagWritten(word = where)) return all.filter { it.hasTag(tag = where) }

        val folder = foldersNamed(where = where, notes = all).singleOrNull()

        val inFolder = folder?.let { found ->
            all.filter { it.file.path.value.startsWith(prefix = "$found/") }
        }.orEmpty()

        val note = context.lookedNamed(name = where)

        return when {
            inFolder.isNotEmpty() -> inFolder
            note != null -> all.filter { it.file.path == note }
            else -> null
        }
    }

    // A folder named by its last name that several folders have is asked, never counted with the others: "Web" added
    // up Projects/Web and Archive/Web (the code review of 2026-12-11).
    private fun sharedFoldersSaid(where: String, context: ToolContext): String? {
        val notes = context.looked.filter { it.file.path.isMarkdown }
        val shared = foldersNamed(where = where, notes = notes)
        if (shared.size < 2) return null

        return "count: ${shared.size} folders are named \"$where\" (${shared.joinToString()}). Call count with " +
            "the whole path of the one the task means, or with each when it means them all."
    }

    // The folders [where] names: the one at that path, else those whose path ends with its folder names, whole
    // names only: "Projects/Web" is Work/Projects/Web, "Web" both Projects/Web and Archive/Web, "eb" neither.
    private fun foldersNamed(where: String, notes: Collection<NoteEntry>): List<String> {
        val wanted = where.trim('/')
        val folders = notes.flatMap { foldersOf(path = it.file.path.value) }.distinct()
        val atPath = folders.filter { it.equals(other = wanted, ignoreCase = true) }

        return atPath.ifEmpty {
            folders.filter { it.endsWith(suffix = "/$wanted", ignoreCase = true) }
        }
    }

    // The folders [path] is in, outermost first: "A/B/c.md" is in "A" and "A/B".
    private fun foldersOf(path: String): List<String> {
        val parts = path.split('/').dropLast(n = 1)
        return parts.indices.map { parts.take(n = it + 1).joinToString(separator = "/") }
    }

    // "How many servings do all the recipes add up to": the property's numbers summed, each note's shown, so the
    // model neither reads every recipe nor adds them up itself (the loop's fifth run answered 10 and 4 for 16).
    private fun summed(property: String, notes: List<NoteEntry>): String? {
        val values = notes.mapNotNull { note ->
            note
                .metadata
                .properties
                .firstOrNull {
                    it.key.equals(
                        other = property.trim(),
                        ignoreCase = true
                    )
                }
                ?.let { numberOf(value = it.value) }
                ?.let {
                    note.file.path.nameWithoutExtension to it
                }
        }

        if (values.isEmpty()) return null

        val total = Arithmetic.written(value = values.sumOf { it.second })
        val each = values.joinToString { "${it.first} ${Arithmetic.written(value = it.second)}" }

        return "count: $property sums $total over ${values.size} notes ($each)."
    }

    private fun numberOf(value: PropertyValue): Double? = when (value) {
        is PropertyValue.Number -> value.text
        is PropertyValue.Text -> value.text
        else -> null
    }?.trim()?.let { FigureValues.valueOf(written = it) }

    private suspend fun wordsIn(notes: List<NoteEntry>, context: ToolContext): Int = noteTextCache
        .textsOf(vaultPath = context.vaultPath, notes = notes)
        .values
        .sumOf { TextOutline.wordsIn(text = it.body) }

    companion object {
        const val NAME = "count"
        const val WHAT = "what"
        const val WHERE = "where"
        private const val PLURAL = "s"
        private val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")
    }
}
