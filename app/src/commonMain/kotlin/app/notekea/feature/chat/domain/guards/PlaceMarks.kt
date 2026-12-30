package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.writing.ListPlaces
import kotlinx.coroutines.flow.asFlow

internal class PlaceMarks(
    private val question: MarkQuestion,
    private val today: DailyNoteCheck,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    suspend fun of(state: TurnState): WhichOpen? {
        val byNote = state.turn.work.changes
            .filter { it.kind == ActionKind.APPEND_TEXT }
            .groupBy { noteOf(it, state) }

        return byNote.firstNotNullOfOrNull { (note, steps) ->
            note?.let { steps.firstNotNullOfOrNull { ofStep(it, note, steps.size == 1, state) } }
        }
    }

    private fun noteOf(step: PlannedStep, state: TurnState): RelativePath? =
        step[ActionField.NOTE]?.let { state.turn.noteNamed(it) }

    private suspend fun ofStep(
        step: PlannedStep,
        note: RelativePath,
        isAlone: Boolean,
        state: TurnState
    ): WhichOpen? {
        val added = step[ActionField.TEXT].orEmpty()
        if (!ListPlaces.isJoining(added)) return null

        val every = placesOf(note, state)
        val places = every.filter { ListPlaces.isHeldBy(it.lines, added) }
        if (every.size < 2 || places.isEmpty()) return null

        val heading = ListPlaces.headingOf(added)
        val said = places.firstOrNull { heading != null && ListPlaces.isSameTitle(it.heading.line, heading) }
        val isElsewhere = heading != null && said == null
        if (!isAlone && heading != null) return null

        val item = ListPlaces.itemOf(added)
        val chosen = state.task.newest.choices.firstNotNullOfOrNull { choice ->
            places.firstOrNull { isOf(note, it, item, choice.chosen) }
        }

        if (chosen == null && (isElsewhere || today.isAt(note, state))) return null
        val open = chosen?.let { listOf(it) } ?: markedOf(places, note, state)
        val settled = chosen ?: open.singleOrNull()?.takeIf { said == null }

        if (settled != null) {
            put(step, settled, state)
            return null
        }

        val isAnswered = state.task.newest.after
            .filterIsInstance<TaskPart.Answered>()
            .any { part -> part.isTyped && part.offered.any { one -> places.any { isOf(note, it, item, one) } } }

        if (isAnswered) return null

        val told = item.takeIf { !isAlone }
        val choices = places.associateWith { Chosen(note, it.heading, told) }
        val titles = places.associate { choices.getValue(it) to titleOf(it, told) }
        val touched = listOfNotNull(said).map { choices.getValue(it) }
        val asked = open.ifEmpty { places }.map { choices.getValue(it) }
        return WhichOpen.of(asked, touched, state.context.today) { titles.getValue(it) }
    }

    private fun isOf(note: RelativePath, place: ListPlaces.Place, item: String, chosen: Chosen?): Boolean =
        chosen?.note == note && chosen.entry == place.heading && (chosen.item == null || chosen.item == item)

    private fun titleOf(place: ListPlaces.Place, item: String?): String =
        item?.let { FrameEntry(it, place.title).label } ?: place.title

    private suspend fun placesOf(note: RelativePath, state: TurnState): List<ListPlaces.Place> {
        val entry = state.turn.notes.filter { it.file.path == note }
        return ListPlaces.of(textsOf(state.turn.vaultPath, entry)[note].orEmpty())
    }

    private suspend fun markedOf(
        places: List<ListPlaces.Place>,
        note: RelativePath,
        state: TurnState
    ): List<ListPlaces.Place> {
        if (places.size == 1) return places

        val alike = places.mapIndexed { at, place ->
            val held = place.lines.take(LINES_SHOWN).joinToString("; ")
            MarkQuestion.Alike(Chosen(note, place.heading), "${place.title} — $held", at)
        }

        return question
            .markedOf(alike.asFlow(), MarkQuestion.Things.PLACES, state)
            .orEmpty()
            .map { places[it.at] }
    }

    private fun put(step: PlannedStep, place: ListPlaces.Place, state: TurnState) {
        val text = ListPlaces.under(place.heading, step[ActionField.TEXT].orEmpty())
        state.turn.work.replace(step, step.copy(fields = step.fields + (ActionField.TEXT to text)))
    }

    private companion object {
        const val LINES_SHOWN = 3
    }
}
