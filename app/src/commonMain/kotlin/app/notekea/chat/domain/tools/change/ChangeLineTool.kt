package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.CutList
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath

/**
 * `change_line`: the line is found in the note as it is now ([LineMatch]), so the card shows the note's own line and
 * its replacement; a line the proposal changes already, as that change leaves it ([PlannedLines]). A missing, ambiguous
 * or unchanged line is told to the model, never proposed.
 */
class ChangeLineTool(
    private val noteTextCache: NoteTextCache,
    private val change: ChangeTool = ChangeTools.changeLine,
    private val removal: ChangeTool = ChangeTools.removeLine
) : ChatTool by change {
    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val path = context.noteNamed(call.text(ActionField.NOTE.written))

        // Either may be the line as the note writes it: the models wrote the new one first.
        val written = listOf(ActionField.TEXT, ActionField.LINE)
            .map { call.text(it.written) }
            .filter { it.isNotEmpty() }

        val entry = context.notes.firstOrNull { it.file.path == path }

        // "take deep work off my reading list" is called with the line and an empty text: a removal, not a field left
        // out.
        val isRemoved = call.arguments[ActionField.TEXT.written]?.isBlank() == true && written.size == 1

        // What is missing or unknown the change itself says.
        if (path == null ||
            entry == null ||
            (written.size < 2 && !isRemoved)
        ) {
            return change.run(call, context)
        }

        // One line takes one line's place: lines added under it are append's or add_task's, a date set_property's.
        // Either argument may be the new line, so neither writes several (the code review of 2026-12-11).
        if (!isRemoved && written.any { '\n' in it }) {
            return ToolResult(
                "$name: not added. text is the one line that takes the line's place. To add lines, " +
                    "call append or add_task; to set a property, set_property."
            )
        }

        val body = noteTextCache.bodyOf(context.vaultPath, entry).orEmpty()
        val planned = PlannedLines.of(body, path, context)
        val place = planned.labelled(written.last())

        // The headings the line was said with, copied into the new one, are no part of it.
        val headings = place?.let { it.label.removePrefix(it.line) }.orEmpty()
        val text = call.text(ActionField.TEXT.written).removeSuffix(headings)
        val said = if (place == null) written else listOf(text, place.line).filter { it.isNotEmpty() }
        val changer = said.firstNotNullOfOrNull { planned.changerOf(it) }
        if (changer != null) return changedAlready(changer)

        // The entry the frame settled is the line, as the code showed it, and where; else the one a written line means.
        val other = planned.otherSaid(name, written)
        if (other != null) return other
        val meant = planned.meantBy(written, place)

        val there = LinePlace.under(planned.lines, meant?.line.orEmpty(), meant?.section)
        if (isRemoved) return removed(call, path, planned, there, meant?.line ?: said.single(), context)

        val lines = there.map { it.value }

        val found = (listOfNotNull(meant?.line) + said.reversed()).firstNotNullOfOrNull {
            matchOf(lines = lines, wanted = it, text = text) as? LineMatch.One
        } ?: return propertyOf(entry, said) ?: unfound(
            path,
            planned,
            lines,
            said.last()
        )

        if (found.copies > 1 && context.frame?.isEvery != true) {
            return planned.untold(name, there.filter { LinePlace.isSame(it.value, found.line) })
        }

        val new = newOf(said, lines, found, text)

        // The line chosen, said as it was before the proposal changed it, is no piece of what it is now.
        val isEntry = context.frame?.entryOf(path)?.let { LinePlace.isSame(it.line, said.last()) } == true
        val part = if (isEntry) found.line else said.last()

        return wholeOf(
            found.line,
            part,
            new = new,
            context = context
        )
            ?: changed(
                call,
                there[found.at],
                planned,
                new = new?.let {
                    LineEdit.inPlaceOf(
                        part,
                        found.line,
                        it
                    ) ?: it
                },
                context = context
            )
    }

    // The line a change of the proposal has already: told as that change leaves it, so the two are made one.
    private fun changedAlready(change: PlannedStep): ToolResult {
        val line = change[ActionField.LINE].orEmpty().trim()

        val now = change[ActionField.TEXT]
            ?.takeIf { change.kind == ActionKind.CHANGE_LINE }
            ?.trim()
            ?: return ToolResult("$name: not added. The proposal already takes out the line \"$line\".")

        return ToolResult(
            "$name: not added. The proposal already changes \"$line\" to \"$now\". If it must read otherwise, call " +
                "$name with line as \"$now\", and text as the whole line must read."
        )
    }

    // The line of [lines] [wanted] means. The new [text] holds words of the line it changes, so as the line it means
    // only one written as it, never a line whose words it holds: "Green tea" in a note with no "Coffee" was its
    // "- Tea", and the card changed it to "- Coffee" (the code review of 2026-12-11).
    private fun matchOf(
        lines: List<String>,
        wanted: String,
        text: String
    ): LineMatch = LineMatch.of(
        lines,
        wanted,
        wanted == text
    )

    private fun newOf(
        said: List<String>,
        lines: List<String>,
        found: LineMatch.One,
        text: String
    ): String? {
        // The new line is the one written that does not mean the line found; when both do ("Call mom tonight"
        // holds "Call mom"), the one that does not read as it.
        val meaning = said.filter {
            val match = matchOf(lines, it, text)
            (match as? LineMatch.One)?.at == found.at
        }

        return (said - meaning.toSet()).firstOrNull() ?: said.firstOrNull {
            !LineEdit.isAsWritten(it, found.line)
        }
    }

    // A piece of the line written as the line, and a new one that may lose the rest: told once, with the whole line.
    private fun wholeOf(
        line: String,
        part: String,
        context: ToolContext,
        new: String?
    ): ToolResult? {
        val isPiece = new != null && LineEdit.inPlaceOf(part = part, old = line, new = new) == null

        val isTold = isPiece && context.work.told.add(Told.LINE_PIECE, name)
        if (!isTold) return null

        return ToolResult(
            "$name: not added yet. \"$part\" is only a piece of the line, which reads " +
                "\"${line.trim()}\". Call $name with line as that whole line, and text as the whole line must read."
        )
    }

    private suspend fun removed(
        call: ToolCall,
        path: RelativePath,
        planned: PlannedLines,
        there: List<IndexedValue<String>>,
        wanted: String,
        context: ToolContext
    ): ToolResult {
        val alike = removableOf(there, wanted)
        val texts = alike.map { it.value.trim() }.distinct()

        if (texts.size > 1) {
            planned.offer(texts)
            return ToolResult("$name: not added. ${severalOf(path, texts, wanted)}", isAsking = true)
        }

        val found = alike.firstOrNull() ?: return ToolResult(
            "$name: not added. ${noneOf(path, there.map { it.value }, wanted)}"
        )

        val section = planned.sectionOf(found)
        val isTold = alike.size == 1 || context.frame?.isEvery == true

        if (!isTold || LineEdit.removed(planned.text, found.value, section) == null) {
            return planned.untold(name, alike)
        }

        return proposed(removal, call, found, planned, context)
    }

    // The change of the line of [found], from what the note writes, in place of the one that writes it as it is here.
    private suspend fun proposed(
        tool: ChangeTool,
        call: ToolCall,
        found: IndexedValue<String>,
        planned: PlannedLines,
        context: ToolContext,
        text: String? = null
    ): ToolResult {
        val writer = planned.writerOf(found)
        val line = writer?.get(ActionField.LINE) ?: found.value.trim()
        val written = text?.let { mapOf(ActionField.TEXT.written to it) }.orEmpty()
        val resolved = call.copy(arguments = call.arguments + (ActionField.LINE.written to line) + written)
        val section = if (writer == null) planned.sectionOf(found) else writer.section
        return tool.run(resolved, context, StepPlace(section, writer))
    }

    // The lines [wanted] may mean to take out: the one written so, else those of its words, else those that hold them.
    // Never one that says less ("Milk" for "almond milk"), and each place counts: "- Milk" is in two shops' lists.
    private fun removableOf(there: List<IndexedValue<String>>, wanted: String): List<IndexedValue<String>> = there
        .filter {
            it.value.trim() == wanted
        }.ifEmpty {
            TaskMatch.closest(
                there.filter { it.value.isNotBlank() },
                LineEdit.textOf(wanted),
                true
            ) { LineEdit.textOf(it.value) }
        }

    // A line written as a property of the note ("rating: 4"): the frontmatter is set_property's, never a line's.
    private fun propertyOf(entry: NoteEntry, said: List<String>): ToolResult? {
        val property = entry
            .metadata
            .properties
            .map { it.key }
            .firstOrNull { key ->
                said.any { it.trim().startsWith("$key:", true) }
            } ?: return null

        return ToolResult(
            "$name: not added. \"$property\" is a property of the note, not a line of it: call " +
                "set_property with the note, \"$property\" and its value."
        )
    }

    private fun unfound(
        path: RelativePath,
        planned: PlannedLines,
        lines: List<String>,
        wanted: String
    ): ToolResult {
        val match = LineMatch.of(lines, wanted)

        return if (match is LineMatch.Several) {
            planned.offer(match.lines)
            ToolResult("$name: not added. ${severalOf(path, match.lines, wanted)}", isAsking = true)
        } else {
            ToolResult("$name: not added. ${noneOf(path, lines, wanted)}")
        }
    }

    private fun severalOf(path: RelativePath, lines: List<String>, wanted: String): String =
        "${lines.size} lines of ${path.bare()} read like \"$wanted\":\n" +
            lines.joinToString("\n") +
            "\nCall $name with the one the task means as line, or ask_user with them as the options when it does " +
            "not say."

    private fun noneOf(path: RelativePath, lines: List<String>, wanted: String): String =
        "No line of ${path.bare()} reads like \"$wanted\". Its lines:\n" +
            shownOf(lines, wanted) +
            "\nCall $name with line as the note writes it, or say the line is not there."

    private suspend fun changed(
        call: ToolCall,
        found: IndexedValue<String>,
        planned: PlannedLines,
        context: ToolContext,
        new: String?
    ): ToolResult {
        val old = found.value
        val text = new?.let { LineEdit.written(old, it) }

        // The proposal ticks it: the note's open box, copied into the new line, is not asked back.
        val written = if (planned.isTicked(old)) text?.let(LineEdit::ticked) else text

        // Its marks are no change, its box is: "- [ ] Restock gloves" ticked does not read so already.
        val isSame = written == null || LineEdit.isAsWritten(written, old)

        if (written == null || isSame) {
            return ToolResult(
                "$name: not added. The line already reads \"${old.trim()}\": write in text what it " +
                    "must become, or say it is already so."
            )
        }

        if (LineEdit.changed(planned.text, old, written, planned.sectionOf(found)) == null) {
            return planned.untold(name, planned.lines.withIndex().filter { it.value.trim() == old.trim() })
        }

        return proposed(change, call, found, planned, context, written)
    }

    // The note's lines that share a word with [wanted], else its first ones: what the model can write as text.
    private fun shownOf(lines: List<String>, wanted: String): String {
        val words = TaskMatch
            .plain(text = wanted)
            .split(' ')
            .filter { it.length >= WORD_CHARS }

        val written = lines.filter { it.isNotBlank() }

        val sharing = written.filter { line ->
            val plain = TaskMatch.plain(line)

            words.any {
                it in plain
            }
        }

        return sharing
            .ifEmpty { written }
            .map { it.trim() }
            .let { CutList.inLines(it, MOST_LINES) }
            .ifEmpty { "(none)" }
    }

    private companion object {
        const val MOST_LINES = 15
        const val WORD_CHARS = 3
    }
}
