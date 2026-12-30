package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.LineMatch
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.actions.TaskMatch
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.CutList
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.writing.LineEdit
import app.notekea.feature.chat.domain.writing.LinePlace

class ChangeLineTool(
    private val noteTextCache: NoteTextCache,
    private val change: ChangeTool = ChangeTools.changeLine,
    private val removal: ChangeTool = ChangeTools.removeLine
) : ChatTool by change {
    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val path = context.noteNamed(call.text(ActionField.NOTE.written))

        val written = listOf(ActionField.TEXT, ActionField.LINE)
            .map { call.text(it.written) }
            .filter { it.isNotEmpty() }

        val entry = context.notes.firstOrNull { it.file.path == path }

        val isRemoved = call.arguments[ActionField.TEXT.written]?.isBlank() == true && written.size == 1

        if (path == null ||
            entry == null ||
            (written.size < 2 && !isRemoved)
        ) {
            return change.run(call, context)
        }

        // One line replaces one line; added lines are append's or add_task's.
        if (!isRemoved && written.any { '\n' in it }) {
            return ToolResult(
                "$name: not added. text is the one line that takes the line's place. To add lines, " +
                    "call append or add_task; to set a property, set_property."
            )
        }

        val body = noteTextCache.bodyOf(context.vaultPath, entry).orEmpty()
        val planned = PlannedLines.of(body, path, context)
        val place = planned.labelled(written.last())

        val headings = place?.let { it.label.removePrefix(it.line) }.orEmpty()
        val text = call.text(ActionField.TEXT.written).removeSuffix(headings)
        val said = if (place == null) written else listOf(text, place.line).filter { it.isNotEmpty() }
        val changer = said.firstNotNullOfOrNull { planned.changerOf(it) }
        if (changer != null) return changedAlready(changer)

        val other = planned.otherSaid(name, written)
        if (other != null) return other
        val meant = planned.meantBy(written, place)

        val there = LinePlace.under(planned.lines, meant?.line.orEmpty(), meant?.section)
        if (isRemoved) return removed(call, path, planned, there, meant?.line ?: said.single(), context)

        val lines = there.map { it.value }

        val found = (listOfNotNull(meant?.line) + said.reversed()).firstNotNullOfOrNull {
            LineMatch.of(lines, it) as? LineMatch.One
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

        // The chosen line as it was before the proposal changed it is not a fragment of what it is now.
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

    private fun newOf(
        said: List<String>,
        lines: List<String>,
        found: LineMatch.One,
        text: String
    ): String? {
        val meaning = said.filter {
            val match = LineMatch.of(lines, it)
            (match as? LineMatch.One)?.at == found.at
        }

        return (said - meaning.toSet()).firstOrNull()
            ?: said.firstOrNull { !LineEdit.isAsWritten(it, found.line) }
            ?: text.takeUnless { LineEdit.isSameText(it, found.line) }
    }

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
            return planned.alike(name, ActionField.LINE, texts, wanted)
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

    // Never a line that says less ("Milk" for "almond milk"), and each place counts.
    private fun removableOf(there: List<IndexedValue<String>>, wanted: String): List<IndexedValue<String>> = there
        .filter {
            it.value.trim() == wanted
        }.ifEmpty {
            TaskMatch.closest(
                there.filter { it.value.isNotBlank() },
                LineEdit.textOf(wanted)
            ) { LineEdit.textOf(it.value) }
        }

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
            planned.alike(name, ActionField.LINE, match.lines, wanted)
        } else {
            ToolResult("$name: not added. ${noneOf(path, lines, wanted)}")
        }
    }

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

        val written = if (planned.isTicked(old)) text?.let(LineEdit::ticked) else text

        val isSame = written == null || LineEdit.isSameText(written, old)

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
