package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath

/**
 * `change_line` (4.2): the line is found in the note as it is now ([LineMatch]) before the change is added, from the
 * frame's entry or the line written, so the card shows the note's own line and the one written in its place. A line
 * the note does not write, several alike, or a line already as asked is said to the model, never proposed.
 */
class ChangeLineTool(
    private val noteTextCache: NoteTextCache,
    private val change: ChangeTool = ChangeTools.changeLine,
    private val removal: ChangeTool = ChangeTools.removeLine
) : ChatTool by change {
    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val path = context.noteNamed(name = call.text(name = ActionField.NOTE.written))

        // Either may be the line as the note writes it: the models wrote the new one first.
        val said = listOf(ActionField.TEXT, ActionField.LINE)
            .map { call.text(name = it.written) }
            .filter { it.isNotEmpty() }

        val entry = context.notes.firstOrNull { it.file.path == path }

        // "take deep work off my reading list" is called with the line and an empty text: a removal, not a field left
        // out.
        val isRemoved =
            call.arguments[ActionField.TEXT.written]?.isBlank() == true && said.size == 1

        // What is missing or unknown the change itself says.
        if (path == null ||
            entry == null ||
            (said.size < 2 && !isRemoved)
        ) {
            return change.run(call = call, context = context)
        }

        // One line takes one line's place: lines added under it are append's or add_task's, a date set_property's.
        // Either argument may be the new line, so neither writes several (the code review of 2026-12-11).
        if (!isRemoved && said.any { '\n' in it }) {
            return ToolResult(
                forModel = "$name: not added. text is the one line that takes the line's place. To add lines, " +
                    "call append or add_task; to set a property, set_property."
            )
        }

        val lines = noteTextCache
            .textsOf(vaultPath = context.vaultPath, notes = listOf(entry))[path]
            ?.body
            ?.lines()
            .orEmpty()

        if (isRemoved) {
            return removed(
                call = call,
                path = path,
                lines = lines,
                wanted = said.single(),
                context = context
            )
        }

        // The entry the frame settled is the line, as the code showed it; else the one a written line means.
        val settled = context.frame?.takeIf { it.meant == path }?.entry

        val text = call.text(name = ActionField.TEXT.written)

        val found = (listOfNotNull(settled) + said.reversed()).firstNotNullOfOrNull {
            matchOf(lines = lines, wanted = it, text = text) as? LineMatch.One
        } ?: return propertyOf(entry = entry, said = said) ?: unfound(
            path = path,
            lines = lines,
            wanted = said.last()
        )

        val new = newOf(said = said, lines = lines, found = found, text = text)

        return wholeOf(
            line = found.line,
            part = said.last(),
            new = new,
            context = context
        )
            ?: changed(
                call = call,
                old = found.line,
                new = new?.let {
                    LineEdit.inPlaceOf(
                        part = said.last(),
                        old = found.line,
                        new = it
                    ) ?: it
                },
                context = context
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
        lines = lines,
        wanted = wanted,
        isShown = wanted == text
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
            val match = matchOf(lines = lines, wanted = it, text = text)
            (match as? LineMatch.One)?.at == found.at
        }

        return (said - meaning.toSet()).firstOrNull() ?: said.firstOrNull {
            !isAsWritten(it, found.line)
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

        val isTold = isPiece && context.work.warn(about = "$name piece")
        if (!isTold) return null

        return ToolResult(
            forModel = "$name: not added yet. \"$part\" is only a piece of the line, which reads " +
                "\"${line.trim()}\". Call $name with line as that whole line, and text as the whole line must read."
        )
    }

    private suspend fun removed(
        call: ToolCall,
        path: RelativePath,
        lines: List<String>,
        wanted: String,
        context: ToolContext
    ): ToolResult {
        val alike = removableOf(lines = lines, wanted = wanted)
        val texts = alike.map { it.trim() }.distinct()

        if (texts.size > 1) {
            return ToolResult(forModel = "$name: not added. ${severalOf(path = path, lines = texts, wanted = wanted)}")
        }

        val found = texts.singleOrNull() ?: return ToolResult(
            forModel = "$name: not added. ${noneOf(path = path, lines = lines, wanted = wanted)}"
        )

        if (alike.size > 1) {
            return ToolResult(
                forModel = "$name: not added. ${path.bare()} writes \"$found\" ${alike.size} times, and $name " +
                    "cannot tell them apart: call ${ChangeTools.rewriteNote.name} with the one to leave out, by the " +
                    "heading it is under."
            )
        }

        return removal.run(
            call = call.copy(arguments = call.arguments + (ActionField.LINE.written to found)),
            context = context
        )
    }

    // The lines [wanted] may mean to take out: the one written so, else those of its words, else those that hold them.
    // Never one that says less ("Milk" for "almond milk"), and each place counts: "- Milk" is in two shops' lists.
    private fun removableOf(lines: List<String>, wanted: String): List<String> = lines
        .filter {
            it.trim() == wanted
        }
        .ifEmpty {
            TaskMatch.closest(
                items = lines.filter { it.isNotBlank() },
                wanted = LineEdit.textOf(line = wanted),
                isShown = true
            ) { LineEdit.textOf(line = it) }
        }

    // A line written as a property of the note ("rating: 4"): the frontmatter is set_property's, never a line's.
    private fun propertyOf(entry: NoteEntry, said: List<String>): ToolResult? {
        val property = entry
            .metadata
            .properties
            .map { it.key }
            .firstOrNull { key ->
                said.any { it.trim().startsWith(prefix = "$key:", ignoreCase = true) }
            } ?: return null

        return ToolResult(
            forModel = "$name: not added. \"$property\" is a property of the note, not a line of it: call " +
                "set_property with the note, \"$property\" and its value."
        )
    }

    private fun unfound(path: RelativePath, lines: List<String>, wanted: String): ToolResult {
        val match = LineMatch.of(lines = lines, wanted = wanted)

        val said = if (match is LineMatch.Several) {
            severalOf(path = path, lines = match.lines, wanted = wanted)
        } else {
            noneOf(path = path, lines = lines, wanted = wanted)
        }

        return ToolResult(forModel = "$name: not added. $said")
    }

    private fun severalOf(path: RelativePath, lines: List<String>, wanted: String): String =
        "${lines.size} lines of ${path.bare()} read like \"$wanted\":\n" +
            lines.joinToString(separator = "\n") +
            "\nCall $name with the one the task means as line, or ask_user with them as the options when it does " +
            "not say."

    private fun noneOf(path: RelativePath, lines: List<String>, wanted: String): String =
        "No line of ${path.bare()} reads like \"$wanted\". Its lines:\n" +
            shownOf(lines = lines, wanted = wanted) +
            "\nCall $name with line as the note writes it, or say the line is not there."

    private suspend fun changed(
        call: ToolCall,
        old: String,
        context: ToolContext,
        new: String?
    ): ToolResult {
        val written = new?.let { LineEdit.written(old = old, new = it) }

        // Its marks are no change, its box is: "- [ ] Restock gloves" ticked does not read so already.
        val isSame = written == null || isAsWritten(written = written, old = old)

        if (written == null || isSame) {
            return ToolResult(
                forModel = "$name: not added. The line already reads \"${old.trim()}\": write in text what it " +
                    "must become, or say it is already so."
            )
        }

        val resolved = call.copy(
            arguments = call.arguments +
                (ActionField.LINE.written to old) +
                (ActionField.TEXT.written to written)
        )

        return change.run(call = resolved, context = context)
    }

    // The note's lines that share a word with [wanted], else its first ones: what the model can write as text.
    private fun shownOf(lines: List<String>, wanted: String): String {
        val words = TaskMatch
            .plain(text = wanted)
            .split(' ')
            .filter { it.length >= WORD_CHARS }

        val written = lines.filter { it.isNotBlank() }

        val sharing = written.filter { line ->
            val plain = TaskMatch.plain(text = line)

            words.any {
                it in plain
            }
        }

        return sharing
            .ifEmpty { written }
            .take(n = MOST_LINES)
            .joinToString(separator = "\n") { it.trim() }
            .ifEmpty { "(none)" }
    }

    // Whether [written] says what [old] does: the same text, and its task box, if any, ticked alike.
    private fun isAsWritten(written: String, old: String): Boolean {
        val isSameText = plainOf(line = written) == plainOf(line = old)
        return isSameText && LineEdit.boxOf(line = written) == LineEdit.boxOf(line = old)
    }

    private fun plainOf(line: String): String = TaskMatch.plain(text = LineEdit.textOf(line = line))

    private companion object {
        const val MOST_LINES = 15
        const val WORD_CHARS = 3
    }
}
