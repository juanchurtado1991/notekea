package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.frame.CandidateLines
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.FrameWords
import app.notekea.feature.chat.domain.frame.NoteEntries
import app.notekea.feature.chat.domain.frame.RequestWords
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.writing.LineEdit
import app.notekea.feature.chat.domain.writing.LinePlace

internal object ChangedLines {
    fun of(step: PlannedStep, frame: TaskFrame, rewrites: List<ActionStep>): List<FrameEntry> {
        if (step.kind != ActionKind.REWRITE_NOTE) return overwrittenBy(step, frame)
        val rewrite = rewrites.firstOrNull { it.notes == frame.notes } ?: return emptyList()
        return rewordedBy(rewrite)
    }

    fun isOver(step: PlannedStep): Boolean = step.kind == ActionKind.REWRITE_NOTE || lineOf(step) != null

    fun lineOf(step: PlannedStep): String? = when (step.kind) {
        ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> step[ActionField.LINE]
        ActionKind.COMPLETE_TASK -> step[ActionField.TEXT]
        else -> null
    }

    private fun overwrittenBy(step: PlannedStep, frame: TaskFrame): List<FrameEntry> {
        val line = lineOf(step) ?: return emptyList()
        val new = step[ActionField.TEXT].takeIf { step.kind == ActionKind.CHANGE_LINE }.orEmpty()
        val copied = frame.lines?.let { copiedIn(it, line, new) }
        if (LineMarks.of(line).isSectionHeading) return listOfNotNull(copied)

        val places = LinePlace.copied(frame.lines?.everyLine.orEmpty(), line) { it }
        val section = step.section
        val own = places.firstOrNull { section == null || it.section == section }
        return listOfNotNull(own ?: FrameEntry(line, section.orEmpty()), copied)
    }

    fun copiedIn(lines: CandidateLines, old: String, new: String): FrameEntry? {
        if (LinePlace.copied(lines.entries, old) { it }.isNotEmpty()) return null
        val had = FrameWords.everyOf(old)
        val added = (RequestWords.longOf(new) + FrameWords.namesSaidIn(new)).filterNot { FrameWords.holds(had, it) }

        val copied = lines.entries.associateWith { line ->
            val own = FrameWords.everyOf(line.line)
            added.filter { FrameWords.holds(own, it) }
        }

        return copied
            .filterValues { it.any(lines::isOfThing) }
            .maxWithOrNull(compareBy({ it.value.size }, { it.key in lines.chosen }))
            ?.key
    }

    private fun rewordedBy(rewrite: ActionStep): List<FrameEntry> {
        val old = rewrite.line.orEmpty()
        val new = rewrite.content.joinToString("\n") { it.text }

        val gone = old.lines().mapNotNullTo(mutableListOf()) { line -> wordsOf(line).takeIf { it.isNotEmpty() } }
        new.lines().forEach { gone.remove(wordsOf(it)) }

        val kept = NoteEntries.of(new).map { it.section to wordsOf(it.line) }
        val (inPlace, displaced) = NoteEntries.of(old).partition { (it.section to wordsOf(it.line)) in kept }

        return (displaced + inPlace).filter { gone.remove(wordsOf(it.line)) }
    }

    private fun wordsOf(line: String): List<String> {
        val text = LineEdit.textOf(line)
        return TextFolder.words(text) + FrameWords.everyOf(text)
    }
}
