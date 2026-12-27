package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.frame.SaidWords
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/** An end made where nothing the person said tells which line of a note is meant: they are asked which. */
internal object UnsettledEnd {
    /**
     * The frame the turn of [state] may not end before the person answers: between the line it changes and those the
     * request does not tell it from, or the lines left open when it changes nothing, or no line where one is meant.
     * Null when each it changes is told. The rest it changes is worked on again with the answer. A line of a note the
     * frame does not mean is told from those of that note, by its text among the [texts] of [toRead]. One that was
     * offered, and answered in words, is worked out by the model with the answer: it is not asked about again. Once the
     * person chose a line, nothing more is asked of that request: the card shows every line it changes.
     * What the request says in the language of a note, when that was asked, is in [said]. A note written again changes
     * the entries its text, once [written], has no longer: before it is, nothing is known to ask about.
     */
    fun of(
        state: TurnState,
        texts: Map<RelativePath, String> = emptyMap(),
        said: Map<RelativePath, SaidWords> = emptyMap(),
        written: List<ActionStep> = emptyList()
    ): TaskFrame? {
        val newest = state.task.newest
        val isChosen = newest.choices.any { it.chosen?.entry != null }
        val frame = state.frame.takeUnless { isChosen } ?: return null
        val changes = state.turn.work.changes
        val shown = FrameCandidates.of(state.task.own, texts.keys.toList(), texts)

        val lines = changes.flatMap { step ->
            val on = frameOn(step, frame, shown, said, state)
            val changed = if (on == null) emptyList() else linesOf(step, on, state) + rewordedOf(step, on, written)
            changed.map { on to it }
        }

        val answered = newest.optionsAnswered
        val untold = lines.filterNot { (_, line) -> line.line in answered || line.label in answered }

        val doubt = untold.firstNotNullOfOrNull { one ->
            val (on, line) = one
            on?.doubting(line, (lines - one).map { it.second }, state.context.today)
        }

        val isLeft = if (changes.isEmpty()) canBeOne(frame, state) else changes.any { isOfNoLine(it, frame, state) }

        return doubt ?: frame.takeIf { lines.isEmpty() && isLeft && it.openEntries.isNotEmpty() && !it.isAsked }
    }

    /**
     * The notes [of] needs the text of: those the turn of [state] changes a line of that are not the one its frame
     * means, and the one [said] in its own language, with the frame's, whose words are weighed with theirs. None for a
     * request of several, or of no line.
     */
    fun toRead(state: TurnState, said: RelativePath? = null): List<NoteEntry> {
        val frame = state.frame?.takeIf { it.isOfLine && it.count == FrameCount.ONE } ?: return emptyList()

        val changes = state.turn.work.changes

        val others = changes
            .filter { lineOf(it) != null }
            .mapNotNull { noteOf(it, state) }
            .filter { it != frame.meant }

        val changed = others + listOfNotNull(said)
        val paths = if (changed.isEmpty()) emptySet() else (changed + frame.candidates).toSet()
        return state.turn.notes.filter { it.file.path in paths }
    }

    private fun noteOf(step: PlannedStep, state: TurnState): RelativePath? =
        step[ActionField.NOTE]?.let { state.turn.noteNamed(it) }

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
        val isMeant = note == frame.meant
        val read = shown.firstOrNull { it.path == note && (!isMeant || note in said) }
        val other = read?.let { frame.on(it, shown, state.task, state.context.today, said[note]) }
        val on = other ?: frame.takeIf { isMeant }
        return if (step.kind == ActionKind.COMPLETE_TASK) on?.ofTicked() else on
    }

    // The line [step] changes, as it says it; null when it changes none.
    private fun lineOf(step: PlannedStep): String? = when (step.kind) {
        ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> step[ActionField.LINE]
        ActionKind.COMPLETE_TASK -> step[ActionField.TEXT]
        else -> null
    }

    // The lines of the note [frame] means that [step] changes: the one it writes over, where the note has it, unless it
    // is a heading; and the entry it writes again in a line that is none, which is that entry changed, in two places.
    private fun linesOf(step: PlannedStep, frame: TaskFrame, state: TurnState): List<FrameEntry> {
        val line = lineOf(step) ?: return emptyList()
        val new = step[ActionField.TEXT].takeIf { step.kind == ActionKind.CHANGE_LINE }.orEmpty()
        val copied = frame.targets.firstNotNullOfOrNull { it.asked.copiedIn(line, new) }
        if (LineMarks.of(line).isSectionHeading) return listOfNotNull(copied)

        val written = LinePlace.copied(frame.targets.flatMap { it.asked.written }, line) { it }
        val section = step.section
        val own = written.firstOrNull { section == null || it.section == section }
        return listOfNotNull(own ?: FrameEntry(line, section.orEmpty()), copied)
    }

    // The entries of the note [frame] means that [step] changes, by its text as [written]: those with no line left of
    // exactly their words, each copy counted. Of the copies of one, the first gone is that of a section with none left.
    // A heading, the order and the marks (a list made a table) are no entry's.
    private fun rewordedOf(step: PlannedStep, frame: TaskFrame, written: List<ActionStep>): List<FrameEntry> {
        if (step.kind != ActionKind.REWRITE_NOTE) return emptyList()
        val rewrite = written.firstOrNull { it.kind == step.kind && it.notes == frame.notes } ?: return emptyList()

        val old = rewrite.line.orEmpty()
        val new = rewrite.content.joinToString("\n") { it.text }
        val gone = old.lines().mapNotNullTo(mutableListOf()) { line -> wordsOf(line).takeIf { it.isNotEmpty() } }
        new.lines().forEach { gone.remove(wordsOf(it)) }

        val kept = NoteEntries.of(new).map { it.section to wordsOf(it.line) }

        return NoteEntries
            .of(old)
            .sortedBy { (it.section to wordsOf(it.line)) in kept }
            .filter { gone.remove(wordsOf(it.line)) }
    }

    private fun wordsOf(line: String): Set<String> = FrameWords.everyOf(LineEdit.textOf(line))

    // Whether, with nothing changed, the thing can be one of the lines of the note [frame] means: one writes a word of
    // it, or the turn did not work on other notes alone. The model may have picked the note for a thing that is in one.
    private fun canBeOne(frame: TaskFrame, state: TurnState): Boolean {
        val named = state.found.flatMap { found ->
            val called = listOf(ActionField.NOTE, ActionField.NOTES).flatMap { found.call?.list(it.written).orEmpty() }
            found.result.notes + called
        }

        val worked = named.mapNotNull { state.turn.noteNamed(it) }
        return worked.isEmpty() || frame.meant in worked || frame.targets.any { it.asked.isOfThese() }
    }

    // Whether [step] adds a line where none was asked for, in the note [frame] means: a new phone under the two there
    // are, one of them to change.
    private fun isOfNoLine(step: PlannedStep, frame: TaskFrame, state: TurnState): Boolean {
        val isAdded = step.kind == ActionKind.APPEND_TEXT || step.kind == ActionKind.ADD_TASK
        val isThere = noteOf(step, state).let { it == null || it == frame.meant }
        return isAdded && isThere && state.reading?.isToAdd != true
    }
}
