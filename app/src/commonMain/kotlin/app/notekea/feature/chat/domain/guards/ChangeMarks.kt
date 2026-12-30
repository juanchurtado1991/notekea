package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.frame.FrameCandidates
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.FrameQuestions
import app.notekea.feature.chat.domain.frame.NoteEntries
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.change.PointedNote
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.writing.LineEdit
import app.notekea.feature.chat.domain.writing.NoteProperties
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal class ChangeMarks(
    private val question: MarkQuestion,
    private val today: DailyNoteCheck,
    private val oneOrMore: OneOrMore,
    words: FrameQuestions,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    private val places = PlaceMarks(question, today, textsOf)
    private val doubts = LineDoubts(words, textsOf)

    suspend fun of(state: TurnState, rewrites: List<ActionStep>): WhichOpen? = ofOneOfAll(state)
        ?: ofNote(state)
        ?: places.of(state)
        ?: ofLine(state, rewrites)

    private suspend fun ofOneOfAll(state: TurnState): WhichOpen? =
        whichOf(oneOrMore.openIn(state).map { Chosen(it) }, emptyList(), state)

    private suspend fun ofNote(state: TurnState): WhichOpen? {
        val frame = state.frame
        if (frame != null && frame.count != FrameCount.ONE) return null

        val isOfLine = frame?.isOfLine == true

        return state.turn.work.changes
            .filter { it.kind.isOnNote || (!isOfLine && (it.kind in ActionKind.INTO_TODAY || ChangedLines.isOver(it))) }
            .groupBy { it.kind }
            .firstNotNullOfOrNull { (kind, steps) -> ofChange(kind, steps, state) }
    }

    private suspend fun ofChange(kind: ActionKind, steps: List<PlannedStep>, state: TurnState): WhichOpen? {
        val frame = state.frame
        val notes = ChangedNotes.of(steps, state)

        val isOther =
            frame?.meant != null && !frame.isGuessed && frame.meant !in notes
        if (notes.isEmpty() || isOther || notes.any { isSettled(it, state, frame) }) return null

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

    private fun whichOf(open: List<Chosen>, touched: List<Chosen>, state: TurnState): WhichOpen? =
        WhichOpen.of(open, touched, state.context.today) { labelOf(it.note, state.frame) }

    private fun labelOf(note: RelativePath, frame: TaskFrame?): String = frame?.labels?.get(note) ?: note.bare()

    private fun isSettled(note: RelativePath, state: TurnState, frame: TaskFrame?): Boolean =
        note == state.turn.openNote ||
            note in state.turn.work.settled ||
            state.task.choices.any { it.chosen?.note == note } ||
            state.task.isAnswered(listOf(Chosen(note))) ||
            (frame?.meant == note && !frame.isGuessed) ||
            (frame == null && state.turn.lastNotes.size == 1 && PointedNote.isLast(note, state.turn))

    private fun alikeNotes(note: RelativePath, state: TurnState, frame: TaskFrame?): List<NoteEntry> {
        val near = nearOf(state, frame)
        val own = state.turn.notes.filter { it.file.path == note }

        val beside = state.turn.lookedNotes.filter {
            it.file.path != note && (it.file.path in near || it.file.path.parent == note.parent)
        }

        return own + beside.sortedBy { it.file.path !in near }
    }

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
        val judged = doubts.of(state, rewrites)
        val changed = judged.changed
        if (changed.isEmpty()) return UnsettledEnd.leftOpenIn(state)?.let { WhichOpen(it.choices, it.isCut) }
        if (judged.doubt != null) return askedOf(judged.doubt, state)

        return changed.firstNotNullOfOrNull { one -> ofUnasked(one, changed, state) }
    }

    private fun askedOf(doubt: UnsettledEnd.Doubt, state: TurnState): WhichOpen? {
        val changed = doubt.changed.chosen ?: return null
        return offered(doubt.lines.map { Chosen(changed.note, it) }, listOf(changed), state)
    }

    private suspend fun ofUnasked(
        one: UnsettledEnd.Changed,
        changed: List<UnsettledEnd.Changed>,
        state: TurnState
    ): WhichOpen? {
        val entries = one.on.lines?.entries ?: return null
        if (state.task.isAnswered(listOfNotNull(one.chosen))) return null

        val touched = (listOf(one) + (changed - one)).filter { it.isTicked == one.isTicked }.mapNotNull { it.chosen }

        return when {
            touched.isEmpty() -> null
            one.isTicked -> ofTask(one, touched, state)
            one.line in entries -> null
            else -> ofParagraph(one, changed - one, touched, state)
        }
    }

    private suspend fun ofParagraph(
        one: UnsettledEnd.Changed,
        beside: List<UnsettledEnd.Changed>,
        touched: List<Chosen>,
        state: TurnState
    ): WhichOpen? {
        val note = touched.first().note
        val on = one.on.ofEveryLine()
        val rivals = on.doubting(one.line, beside.map { it.line }).map { Chosen(note, it) }
        val lines = (on.lines?.entries.orEmpty() + one.line).distinct()
        return if (rivals.isEmpty()) null else markedOf(linesOf(note, lines) { it.label }, rivals, touched, state)
    }

    private suspend fun ofTask(one: UnsettledEnd.Changed, touched: List<Chosen>, state: TurnState): WhichOpen? {
        val frame = state.frame ?: return null
        val changed = touched.first()
        val lines = one.on.lines ?: return null
        if (isSettled(changed.note, state, frame)) return null

        val tasks = tasksOpen(changed.note, (lines.entries + one.line).distinct(), frame, state)
        val alike = question.fitting(tasks, MarkQuestion.Things.LINES, state)
        val entries = alike.associate { underNote(it.chosen) to it.chosen }

        val rivals = lines
            .among(entries.keys.toList())
            .rivalsOf(underNote(changed))
            .mapNotNull { entries[it] }
            .filter { it.note != changed.note }

        return if (rivals.isEmpty()) null else markedOf(alike, rivals, touched, state)
    }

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

    private fun underNote(chosen: Chosen): FrameEntry = FrameEntry(chosen.entry?.line.orEmpty(), chosen.note.bare())

    private suspend fun markedOf(
        alike: List<MarkQuestion.Alike>,
        rivals: List<Chosen>,
        touched: List<Chosen>,
        state: TurnState
    ): WhichOpen? {
        val first = rivals.toSet() + touched.first()
        val ordered = alike.sortedBy { it.chosen !in first }.asFlow()

        val marked = question
            .markedOf(ordered, MarkQuestion.Things.LINES, state)
            .orEmpty()
            .map { it.chosen }
            .ifEmpty { alike.map { it.chosen }.filter { it in first } }

        return offered(marked, touched, state)
    }

    private fun offered(open: List<Chosen>, touched: List<Chosen>, state: TurnState): WhichOpen? =
        WhichOpen.of(open, touched, state.context.today) { labelOf(it, open + touched.first()) }

    private fun placeOf(note: RelativePath, entry: FrameEntry): String =
        listOf(note.bare(), entry.section).filter { it.isNotEmpty() }.joinToString(NoteEntries.UNDER)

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
