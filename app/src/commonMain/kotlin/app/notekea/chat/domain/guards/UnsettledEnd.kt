package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.SaidWords
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Whether the person is asked which line of a note they mean, at the end of a turn.
 *
 * 1. Once they clicked a line, nothing more is asked of that request: the card shows every line it changes.
 * 2. A line changed is asked about with its rivals, those the request does not tell it from ([TaskFrame.doubting]).
 *    Never when the request is of several things, nor the line it had settled before the turn.
 * 3. With no line changed, the lines the frame left open are asked about in two cases: the turn changed nothing, unless
 *    it worked on other notes alone ([canBeOne]); or it added a line nobody asked to add ([isAddedUnasked]).
 *
 * It is looked at too when the model asks which one and gives nothing to choose from, before what it says is shown.
 */
internal object UnsettledEnd {
    // A line the turn changed, and the request read [on] its note.
    private class Changed(val on: TaskFrame, val line: FrameEntry)

    /**
     * The frame that asks, or null. The turn's [state] says what it changed; a line of a note its frame does not mean
     * is looked at among the [texts] of [toRead]. [said] is the request in the language of a note, once that was asked,
     * and [rewrites] the notes written again, whose changes are known only then.
     */
    fun of(
        state: TurnState,
        texts: Map<RelativePath, String> = emptyMap(),
        said: Map<RelativePath, SaidWords> = emptyMap(),
        rewrites: List<ActionStep> = emptyList()
    ): TaskFrame? {
        val newest = state.task.newest
        val isChosen = newest.choices.any { it.chosen?.entry != null }
        val frame = state.frame.takeUnless { isChosen } ?: return null

        val shown = FrameCandidates.of(state.task.own, texts.keys.toList(), texts)

        val changed = state.turn.work.changes.flatMap { step ->
            val on = frameOn(step, frame, shown, said, state) ?: return@flatMap emptyList()
            ChangedLines.of(step, on, rewrites).map { Changed(on, it) }
        }

        return doubtOf(changed, state) ?: frame.takeIf { changed.isEmpty() && isLeftOpen(it, state) }
    }

    /**
     * The notes [of] needs the text of: those the turn of [state] changes a line of that are not the one its frame
     * means, and the one [said] in its own language, with the frame's, whose words are weighed with theirs. None for a
     * request of several, or of no line.
     */
    fun toRead(state: TurnState, said: RelativePath? = null): List<NoteEntry> {
        val frame = state.frame?.takeIf { it.isOfOneLine } ?: return emptyList()

        val others = state.turn.work.changes
            .filter { ChangedLines.saidIn(it) != null }
            .mapNotNull { noteOf(it, state) }
            .filter { it != frame.meant }

        val changed = others + listOfNotNull(said)
        val paths = if (changed.isEmpty()) emptySet() else (changed + frame.candidates).toSet()
        return state.turn.notes.filter { it.file.path in paths }
    }

    // The first of [changed] the request does not tell from others. One that was offered, and answered in words, is the
    // model's to work out with the answer: it is not asked about again.
    private fun doubtOf(changed: List<Changed>, state: TurnState): TaskFrame? {
        val answered = state.task.newest.optionsAnswered

        return changed
            .filterNot { it.line.line in answered || it.line.label in answered }
            .firstNotNullOfOrNull { one ->
                one.on.doubting(one.line, (changed - one).map { it.line }, state.context.today)
            }
    }

    // Whether the lines [frame] left open are still to ask about, when the turn changed none of them.
    private fun isLeftOpen(frame: TaskFrame, state: TurnState): Boolean {
        if (frame.openEntries.isEmpty() || frame.isAsked) return false
        val changes = state.turn.work.changes
        return if (changes.isEmpty()) canBeOne(frame, state) else changes.any { isAddedUnasked(it, frame, state) }
    }

    // Whether, with nothing changed, the thing can be one of the lines of the note [frame] means: one writes a word of
    // it, or the turn did not work on other notes alone. The model may have picked the note for a thing that is in one.
    private fun canBeOne(frame: TaskFrame, state: TurnState): Boolean {
        val named = state.found.flatMap { found ->
            val called = listOf(ActionField.NOTE, ActionField.NOTES).flatMap { found.call?.list(it.written).orEmpty() }
            found.result.notes + called
        }

        val worked = named.mapNotNull { state.turn.noteNamed(it) }
        return worked.isEmpty() || frame.meant in worked || frame.lines?.hasWordOfThing() == true
    }

    // Whether [step] adds a line where none was asked for, in the note [frame] means: a new phone under the two there
    // are, one of them to change.
    private fun isAddedUnasked(step: PlannedStep, frame: TaskFrame, state: TurnState): Boolean {
        val isAdded = step.kind == ActionKind.APPEND_TEXT || step.kind == ActionKind.ADD_TASK
        val isThere = (noteOf(step, state) ?: frame.meant) == frame.meant
        return isAdded && isThere && state.reading?.isToAdd != true
    }

    // [frame], or the same request on the note [step] changes when it is another; null when that one was not read. For
    // a task marked done, of those still to do alone.
    private fun frameOn(
        step: PlannedStep,
        frame: TaskFrame,
        shown: List<FrameCandidates.Candidate>,
        said: Map<RelativePath, SaidWords>,
        state: TurnState
    ): TaskFrame? {
        val note = noteOf(step, state) ?: frame.meant
        val read = shown.firstOrNull { it.path == note }

        val on = when {
            // Its own note, in the person's words.
            note == frame.meant && (read == null || note !in said) -> frame

            // Another note, or its own said in the note's language too.
            read != null -> frame.on(read, shown, state.task, state.context.today, said[note])

            // Another, whose text nobody read.
            else -> null
        }

        return if (step.kind == ActionKind.COMPLETE_TASK) on?.ofUnticked() else on
    }

    private fun noteOf(step: PlannedStep, state: TurnState): RelativePath? =
        step[ActionField.NOTE]?.let { state.turn.noteNamed(it) }
}
