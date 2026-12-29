package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.change.PointedNote
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * The one rule of a change to one thing at the end of a turn: what it touches is marked by the model among its alikes,
 * each as one the request may mean or not ([MarkQuestion]), and the code counts. Two or more marked, or one that is not
 * changed: the person is asked which. It is only looked at when neither the request's words, a click, the memory nor
 * the open note settled it.
 *
 * - **A note**, changed or added to: among those of its folder and those the frame was shown. None marked, or the marks
 *   unread, the change goes on.
 * - **A list or table** an item or a row is added to: among those of its note, as [PlaceMarks] says.
 * - **A line**: among those of its note that write something; a task marked done, among those open in the vault. None
 *   marked, or the marks unread, the person is asked by the words alone ([UnsettledEnd]).
 *
 * The same change made to several notes is asked about when the request is of one: they are those to choose from, with
 * nothing asked of the model, but whether it speaks of one when the frame reads every one ([OneOrMore]). Else
 * `ProposalReview` marks them. Of more alikes than one question holds, the last are left out: neither marked nor
 * offered.
 */
internal class ChangeMarks(
    private val question: MarkQuestion,
    private val today: DailyNoteCheck,
    private val oneOrMore: OneOrMore,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    private val places = PlaceMarks(question, today, textsOf)

    /** What the person is asked to choose between, or null: of the changes of [state], those of its [rewrites] too. */
    suspend fun of(state: TurnState, rewrites: List<ActionStep>): WhichOpen? = ofOneOfAll(state)
        ?: ofNote(state)
        ?: places.of(state)
        ?: ofLine(state, rewrites)

    // Every note the turn changes stands for the one the request speaks of.
    private suspend fun ofOneOfAll(state: TurnState): WhichOpen? =
        whichOf(oneOrMore.openIn(state).map { Chosen(it) }, emptyList(), state)

    // Each kind of change by itself: what else the turn does says nothing of the note one is to.
    private suspend fun ofNote(state: TurnState): WhichOpen? {
        // With no frame, nothing told which note the request is of, and the one changed is the model's own pick.
        val frame = state.frame
        if (frame != null && frame.count != FrameCount.ONE) return null

        val isOfLine = frame?.isOfLine == true

        return state.turn.work.changes
            .filter { it.kind.isOnNote || (!isOfLine && (it.kind in ActionKind.INTO_TODAY || ChangedLines.isOver(it))) }
            .groupBy { it.kind }
            .firstNotNullOfOrNull { (kind, steps) -> ofChange(kind, steps, state) }
    }

    // Which note is meant by a request of one, when the turn makes the change [kind] by [steps].
    private suspend fun ofChange(kind: ActionKind, steps: List<PlannedStep>, state: TurnState): WhichOpen? {
        val frame = state.frame
        val notes = ChangedNotes.of(steps, state)

        // Another note than the one settled is held by `FrameChoice`.
        val isOther =
            frame?.meant != null && !frame.isGuessed && frame.meant !in notes
        if (notes.isEmpty() || isOther || notes.any { isSettled(it, state, frame) }) return null

        // The same change to several is to one of them, unless a folder is named for them all; with no frame, nothing
        // says that the request is of one.
        val changed = notes.map { Chosen(it) }

        if (notes.size > 1) {
            val isOfFolder = steps.any { it[ActionField.FOLDER] != null }
            return if (frame == null || isOfFolder) null else whichOf(changed, changed, state)
        }

        val beside = alikeNotes(notes.single(), state, frame)
        val isAdding = kind in ActionKind.INTO_TODAY
        if (beside.size < 2 || (isAdding && today.isAt(notes.single(), state))) return null

        val things = if (isAdding) MarkQuestion.Things.NOTES_ADDED_TO else MarkQuestion.Things.NOTES
        val marked = question.markedOf(beside.asFlow().map { noteShown(it, state) }, things, state).orEmpty()
        return whichOf(marked.map { it.chosen }, changed, state)
    }

    // Which of the notes [open] is meant, with those [touched] changed.
    private fun whichOf(open: List<Chosen>, touched: List<Chosen>, state: TurnState): WhichOpen? =
        WhichOpen.of(open, touched, state.context.today) { labelOf(it.note, state.frame) }

    private fun labelOf(note: RelativePath, frame: TaskFrame?): String = frame?.labels?.get(note) ?: note.bare()

    // Whether the request's words, the person, the memory or the note open settled that [note] is meant. With no
    // frame, so does being the one note of the last answer.
    private fun isSettled(note: RelativePath, state: TurnState, frame: TaskFrame?): Boolean =
        note == state.turn.openNote ||
            note in state.turn.work.settled ||
            state.task.choices.any { it.chosen?.note == note } ||
            state.task.isAnswered(listOf(Chosen(note))) ||
            (frame?.meant == note && !frame.isGuessed) ||
            (frame == null && state.turn.lastNotes.size == 1 && PointedNote.isLast(note, state.turn))

    // The [note] first and then those near the request, as its folder may hold thousands.
    private fun alikeNotes(note: RelativePath, state: TurnState, frame: TaskFrame?): List<NoteEntry> {
        val near = nearOf(state, frame)
        val own = state.turn.notes.filter { it.file.path == note }

        val beside = state.turn.lookedNotes.filter {
            it.file.path != note && (it.file.path in near || it.file.path.parent == note.parent)
        }

        return own + beside.sortedBy { it.file.path !in near }
    }

    // The notes shown to the [frame], and those the person was asked to choose between and answered in words: the frame
    // reads the answer by itself, and may be shown others.
    private fun nearOf(state: TurnState, frame: TaskFrame?): Set<RelativePath> =
        frame?.candidates.orEmpty().toSet() + state.task.notesTypedOn

    private suspend fun noteShown(note: NoteEntry, state: TurnState): MarkQuestion.Alike {
        val path = note.file.path
        val held = NoteProperties.of(note) + FrameCandidates.gistOf(textOf(note, state))
        val said = held.filter { it.isNotEmpty() }.joinToString("; ")
        return MarkQuestion.Alike(Chosen(path), "${path.bare()} — $said")
    }

    private suspend fun textOf(note: NoteEntry, state: TurnState): String =
        textsOf(state.turn.vaultPath, listOf(note))[note.file.path].orEmpty()

    private suspend fun ofLine(state: TurnState, rewrites: List<ActionStep>): WhichOpen? {
        val texts = textsOf(state.turn.vaultPath, UnsettledEnd.toRead(state))
        val changed = UnsettledEnd.changedIn(state, rewrites, texts)
        if (changed.isEmpty()) return UnsettledEnd.leftOpenIn(state)?.let { WhichOpen(it.choices, it.isCut) }

        return changed.firstNotNullOfOrNull { ofChanged(it, changed, state) }
    }

    private suspend fun ofChanged(
        one: UnsettledEnd.Changed,
        changed: List<UnsettledEnd.Changed>,
        state: TurnState
    ): WhichOpen? {
        val note = one.on.meant ?: return null
        val candidates = one.on.lines ?: return null
        if (state.task.isAnswered(listOf(Chosen(note, one.line)))) return null

        val lines = (candidates.entries + one.line).distinct()
        val rivals = UnsettledEnd.rivalsOf(one, changed - one).map { Chosen(note, it) }

        // The one looked at first, then the others the turn changes.
        val touched = (listOf(one) + (changed - one))
            .filter { it.isTicked == one.isTicked }
            .mapNotNull { other -> other.on.meant?.let { Chosen(it, other.line) } }

        return when {
            one.isTicked -> ofTask(one, lines, rivals, touched, state)
            rivals.isEmpty() -> null
            else -> askedOf(linesOf(note, lines) { it.label }, rivals, touched, state)
        }
    }

    // A task told from the others of its note may be in another note too, unless its own is settled.
    private suspend fun ofTask(
        one: UnsettledEnd.Changed,
        lines: List<FrameEntry>,
        rivals: List<Chosen>,
        touched: List<Chosen>,
        state: TurnState
    ): WhichOpen? {
        val frame = state.frame ?: return null
        val changed = touched.first()
        if (rivals.isEmpty() && isSettled(changed.note, state, frame)) return null

        val alike = question.fitting(tasksOpen(changed.note, lines, frame, state), MarkQuestion.Things.LINES, state)

        val byWords = rivals.ifEmpty {
            val entries = alike.associate { underNote(it.chosen) to it.chosen }
            val told = one.on.lines
                ?.among(entries.keys.toList())
                ?.rivalsOf(underNote(changed))
                .orEmpty()

            told.mapNotNull { entries[it] }
        }

        // Of a request of one task, each of several marked done is one it may mean, whichever the model marks.
        val done = if (touched.size > 1) touched else emptyList()
        return if (byWords.isEmpty()) null else askedOf(alike, byWords, touched, state, done)
    }

    // The open tasks of [note], its [lines]; then those of the notes near the request, and of the rest, each note
    // read only when there is room for more.
    private fun tasksOpen(
        note: RelativePath,
        lines: List<FrameEntry>,
        frame: TaskFrame,
        state: TurnState
    ): Flow<MarkQuestion.Alike> = flow {
        val near = nearOf(state, frame)
        tasksOf(note, lines).forEach { emit(it) }

        state.turn.lookedNotes
            .filter { other -> other.file.path != note && other.metadata.tasks.any { !it.isDone } }
            .sortedBy { it.file.path !in near }
            .forEach { other ->
                val open = NoteEntries.of(textOf(other, state)).filter { LineEdit.isOpen(it.line) }
                tasksOf(other.file.path, open).forEach { emit(it) }
            }
    }

    private fun tasksOf(note: RelativePath, open: List<FrameEntry>): List<MarkQuestion.Alike> =
        linesOf(note, open) { underNote(Chosen(note, it)).label }

    private fun linesOf(
        note: RelativePath,
        lines: List<FrameEntry>,
        textOf: (FrameEntry) -> String
    ): List<MarkQuestion.Alike> = lines.mapIndexed { at, line ->
        MarkQuestion.Alike(Chosen(note, line), textOf(line), at)
    }

    // The line of [chosen] told by its note, not by the headings it is under.
    private fun underNote(chosen: Chosen): FrameEntry = FrameEntry(chosen.entry?.line.orEmpty(), chosen.note.bare())

    // Which of the lines [alike] is meant, with those [touched] changed, the [rivals] of the first by its words, and
    // those that are [always] offered.
    private suspend fun askedOf(
        alike: List<MarkQuestion.Alike>,
        rivals: List<Chosen>,
        touched: List<Chosen>,
        state: TurnState,
        always: List<Chosen> = emptyList()
    ): WhichOpen? {
        // First those no word tells apart, so that no limit leaves them out.
        val first = rivals.toSet() + touched.first()
        val ordered = alike.sortedBy { it.chosen !in first }.asFlow()

        val marked = question
            .markedOf(ordered, MarkQuestion.Things.LINES, state)
            .orEmpty()
            .map { it.chosen }
            .ifEmpty { alike.map { it.chosen }.filter { it in first } }

        val open = (marked + always).distinct()
        return WhichOpen.of(open, touched, state.context.today) { labelOf(it, open + touched.first()) }
    }

    private fun placeOf(note: RelativePath, entry: FrameEntry): String =
        listOf(note.bare(), entry.section).filter { it.isNotEmpty() }.joinToString(NoteEntries.UNDER)

    // How [chosen] is offered among those [open]: as it is written, with its note or its headings when another is too.
    private fun labelOf(chosen: Chosen, open: List<Chosen>): String {
        val entry = chosen.entry ?: return chosen.note.bare()
        val same = open.distinct().filter { it.entry?.line == entry.line }
        val isAloneInNote = same.count { it.note == chosen.note } == 1

        return when {
            same.size < 2 -> entry.line
            same.all { it.note == chosen.note } -> entry.label
            isAloneInNote -> underNote(chosen).label
            else -> FrameEntry(entry.line, placeOf(chosen.note, entry)).label
        }
    }
}
