package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.CandidateLines
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.WordsTold
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Whether the person is asked which line of a note they mean, at the end of a turn. All the rules are told here; those
 * of the words are kept in [CandidateLines.rivalsOf], and that of a line settled before in [TaskFrame.doubting].
 *
 * **A line changed** is asked about with its rivals, the lines the request does not tell it from
 * ([CandidateLines.rivalsOf]). Another line is one for any of three reasons:
 * 1. The changed line has a word only alike one of the thing: every other line. "Luis's visit" may not be Luisa's.
 * 2. The other writes every word **of the request** the changed one does, so every line when it writes none: of "Lena's
 *    payment", hers of May and hers of June. When it writes none that tells a line, and the request says all its words,
 *    "garden spend is now 180" of "Garden | 300", only another said whole is, or one that
 *    writes them all too: "Garden shed".
 * 3. The other writes a word **of the thing** that no changed line does: of "the garage invoice", the garage door, with
 *    the plumber's invoice changed. Not when the changed line points past it, writing each name, code or day of the
 *    thing the other does, and one more; nor while a line is chosen.
 *
 * Before the person is asked, `LineDoubts` asks the model of the words, which may settle it. What these rules leave
 * unasked, a paragraph among others or a task another note has too, is marked by the model (`ChangeMarks`).
 *
 * **Not asked**, whatever the lines write:
 * - of a request that is not of one line. The model says so (`FrameCountReply.isItem`): a whole note, a thing to add
 *   or a question has no lines to tell apart, and one of several things ([TaskFrame.isOfOneLine]) means them all;
 * - of a request for which the person clicked a line: the card shows every line it changes;
 * - of the line settled before the turn, or chosen for an earlier message that goes on;
 * - of a line offered before and answered in words: the model works with the answer;
 * - of the only entry of a note: there is no other to choose, and the card shows it;
 * - when the first question, how many things the request is about, had no reply that could be read: there is no frame.
 *
 * **No line changed**: the lines the frame left open are asked about when the turn changed nothing, unless it worked on
 * other notes alone ([canBeOne]); or when it added a line nobody asked to add ([isAddedUnasked]).
 *
 * When the model itself asks which one and gives nothing to choose from, these rules come first; then what the frame
 * left open is asked about, with its options (`EndQuestion`).
 */
internal object UnsettledEnd {
    /** A [line] the turn changed, marked done when [isTicked]; and the request read [on] its note. */
    class Changed(val on: TaskFrame, val line: FrameEntry, val isTicked: Boolean) {
        /** What the person would choose it by, when the note is known. */
        val chosen: Chosen? = on.meant?.let { Chosen(it, line) }
    }

    /** A line [changed] the request does not tell from others: the [lines] to choose from, it among them. */
    class Doubt(val changed: Changed, val lines: List<FrameEntry>)

    /**
     * The lines the turn of [state] changed, those of its [rewrites] too; none for a request that is not of one line,
     * or once the person chose it. A line of a note its frame does not mean is looked at among the [texts] of [toRead].
     * [told] is what the model said of the request's words for a note.
     */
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

    /**
     * The first of [changed] the request does not tell from others; null when each is told. One that was offered, and
     * answered in words, is the model's to work out with the answer: it is not asked about again.
     */
    fun doubtOf(changed: List<Changed>, state: TurnState): Doubt? = changed
        .filterNot { state.task.isAnswered(listOfNotNull(it.chosen)) }
        .firstNotNullOfOrNull { one ->
            val lines = one.on.doubting(one.line, (changed - one).map { it.line })
            if (lines.isEmpty()) null else Doubt(one, lines)
        }

    /** The frame of [state] when the lines it left open are still to ask about, with no line changed. */
    fun leftOpenIn(state: TurnState): TaskFrame? = askedFrameOf(state)?.takeIf { isLeftOpen(it, state) }

    /**
     * The notes [changedIn] needs the text of: those the turn of [state] changes a line of that are not the one its
     * frame means, and the one [asked] about, with the frame's, whose words are weighed with theirs. None for a request
     * of several, or of no line.
     */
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

    // The frame of a request of one line that the person clicked none of.
    private fun askedFrameOf(state: TurnState): TaskFrame? {
        val newest = state.task.newest
        val isChosen = newest.choices.any { it.chosen?.entry != null }
        return state.frame?.takeIf { it.isOfOneLine && !isChosen }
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
        told: Map<RelativePath, WordsTold>,
        state: TurnState
    ): TaskFrame? {
        val note = noteOf(step, state) ?: frame.meant
        val read = shown.firstOrNull { it.path == note }

        val on = when {
            // Its own note, by the person's words alone.
            note == frame.meant && (read == null || note !in told) -> frame

            // Another note, or its own by what the model told of the words too.
            read != null -> frame.on(read, shown, state.task, state.context.today, told[note])

            // Another, whose text nobody read.
            else -> null
        }

        return if (step.kind == ActionKind.COMPLETE_TASK) on?.ofUnticked() else on
    }

    private fun noteOf(step: PlannedStep, state: TurnState): RelativePath? =
        step[ActionField.NOTE]?.let { state.turn.noteNamed(it) }
}
