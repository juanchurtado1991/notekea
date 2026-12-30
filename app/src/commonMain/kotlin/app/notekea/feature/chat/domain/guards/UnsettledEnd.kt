package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.frame.FrameCandidates
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.frame.WordsTold
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnState

/** A line is in doubt when the request's words do not tell it from others; LineDoubts may ask the model first. */
internal object UnsettledEnd {
    class Changed(val on: TaskFrame, val line: FrameEntry, val isTicked: Boolean) {
        val chosen: Chosen? = on.meant?.let { Chosen(it, line) }
    }

    class Doubt(val changed: Changed, val lines: List<FrameEntry>)

    fun changedIn(
        state: TurnState,
        rewrites: List<ActionStep>,
        texts: Map<RelativePath, String>,
        told: Map<RelativePath, WordsTold> = emptyMap()
    ): List<Changed> {
        val frame = askedFrameOf(state) ?: return emptyList()
        val shown = FrameCandidates.of(state.task.own, texts.keys.toList(), texts)

        return state.turn.work.changes.flatMap { step ->
            val on = frameOn(step, frame, shown, told, state) ?: return@flatMap emptyList()
            val isTicked = step.kind == ActionKind.COMPLETE_TASK
            ChangedLines.of(step, on, rewrites).map { Changed(on, it, isTicked) }
        }
    }

    fun doubtOf(changed: List<Changed>, state: TurnState): Doubt? = changed
        .filterNot { state.task.isAnswered(listOfNotNull(it.chosen)) }
        .firstNotNullOfOrNull { one ->
            val lines = one.on.doubting(one.line, (changed - one).map { it.line })
            if (lines.isEmpty()) null else Doubt(one, lines)
        }

    fun leftOpenIn(state: TurnState): TaskFrame? = askedFrameOf(state)?.takeIf { isLeftOpen(it, state) }

    fun toRead(state: TurnState, asked: RelativePath? = null): List<NoteEntry> {
        val frame = askedFrameOf(state) ?: return emptyList()

        val others = state.turn.work.changes
            .filter { ChangedLines.lineOf(it) != null }
            .mapNotNull { noteOf(it, state) }
            .filter { it != frame.meant }

        val changed = others + listOfNotNull(asked)
        val paths = if (changed.isEmpty()) emptySet() else (changed + frame.candidates).toSet()
        return state.turn.notes.filter { it.file.path in paths }
    }

    private fun askedFrameOf(state: TurnState): TaskFrame? {
        val newest = state.task.newest
        val isChosen = newest.choices.any { it.chosen?.entry != null }
        return state.frame?.takeIf { it.isOfOneLine && !isChosen }
    }

    private fun isLeftOpen(frame: TaskFrame, state: TurnState): Boolean {
        if (frame.openEntries.isEmpty() || frame.isAsked) return false
        val changes = state.turn.work.changes
        return if (changes.isEmpty()) canBeOne(frame, state) else changes.any { isAddedUnasked(it, frame, state) }
    }

    private fun canBeOne(frame: TaskFrame, state: TurnState): Boolean {
        val named = state.found.flatMap { found ->
            val called = listOf(ActionField.NOTE, ActionField.NOTES).flatMap { found.call?.list(it.written).orEmpty() }
            found.result.notes + called
        }

        val worked = named.mapNotNull { state.turn.noteNamed(it) }
        return worked.isEmpty() || frame.meant in worked || frame.lines?.hasWordOfThing() == true
    }

    private fun isAddedUnasked(step: PlannedStep, frame: TaskFrame, state: TurnState): Boolean {
        val isAdded = step.kind == ActionKind.APPEND_TEXT || step.kind == ActionKind.ADD_TASK
        val isThere = (noteOf(step, state) ?: frame.meant) == frame.meant
        return isAdded && isThere && state.reading?.isToAdd != true
    }

    private fun frameOn(
        step: PlannedStep,
        frame: TaskFrame,
        shown: List<FrameCandidates.Candidate>,
        told: Map<RelativePath, WordsTold>,
        state: TurnState
    ): TaskFrame? {
        val note = noteOf(step, state) ?: frame.meant
        val read = shown.firstOrNull { it.path == note }

        val on = when {
            note == frame.meant && (read == null || note !in told) -> frame
            read != null -> frame.on(read, shown, state.task, state.context.today, told[note])
            else -> null
        }

        return if (step.kind == ActionKind.COMPLETE_TASK) on?.ofUnticked() else on
    }

    private fun noteOf(step: PlannedStep, state: TurnState): RelativePath? =
        step[ActionField.NOTE]?.let { state.turn.noteNamed(it) }
}
