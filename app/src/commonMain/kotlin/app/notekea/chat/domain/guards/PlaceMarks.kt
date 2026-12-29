package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.ListPlaces
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.asFlow

/**
 * Which list or table of a note an item or a row goes to, when the note has two or more: the model marks those the
 * request may mean ([MarkQuestion]). One marked is where it goes, unless the turn itself said another. Several marked
 * or none is a doubt, and the person is asked: an item goes to some list, so "none" says the request does not tell.
 *
 * Not looked at: text that is no item nor row, a list with a heading of its own, a table with its own rule, more than
 * one text added, a task, which goes after the last open one, and today's note.
 */
internal class PlaceMarks(
    private val question: MarkQuestion,
    private val today: TodayNote,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    /** What the person is asked to choose between, or null; the item is put under the heading that is settled. */
    suspend fun of(state: TurnState): WhichOpen? {
        val step = state.turn.work.changes
            .singleOrNull { it.kind == ActionKind.APPEND_TEXT }
            ?: return null

        val note = step[ActionField.NOTE]?.let { state.turn.noteNamed(it) } ?: return null
        val added = step[ActionField.TEXT].orEmpty()
        if (!ListPlaces.isJoining(added)) return null

        val places = placesOf(note, state)
        val heading = ListPlaces.headingOf(added)
        val said = places.firstOrNull { heading != null && ListPlaces.isSameTitle(it.heading.line, heading) }
        val isOfItsOwn = heading != null && said == null
        if (places.size < 2 || isOfItsOwn) return null

        val chosen = state.task.newest
            .choiceIn(note)
            ?.let { choice -> places.firstOrNull { it.heading == choice } }

        if (chosen == null && today.isAt(note, state)) return null
        val open = if (chosen != null) listOf(chosen) else markedOf(places, note, state) ?: return null
        val settled = chosen ?: open.singleOrNull()?.takeIf { said == null }

        if (settled != null) {
            put(step, settled, state)
            return null
        }

        // Offered before and answered in words: the model worked with the answer.
        val answered = state.task.newest.optionsAnswered
        if (places.any { it.title in answered }) return null

        val titles = places.associate { Chosen(note, it.heading) to it.title }
        val touched = listOfNotNull(said).map { Chosen(note, it.heading) }
        val asked = open.ifEmpty { places }.map { Chosen(note, it.heading) }
        return WhichOpen.of(asked, touched, state.context.today) { titles.getValue(it) }
    }

    private suspend fun placesOf(note: RelativePath, state: TurnState): List<ListPlaces.Place> {
        val entry = state.turn.notes.filter { it.file.path == note }
        return ListPlaces.of(textsOf(state.turn.vaultPath, entry)[note].orEmpty())
    }

    private suspend fun markedOf(
        places: List<ListPlaces.Place>,
        note: RelativePath,
        state: TurnState
    ): List<ListPlaces.Place>? {
        val alike = places.mapIndexed { at, place ->
            val held = place.lines.take(LINES_SHOWN).joinToString("; ")
            MarkQuestion.Alike(Chosen(note, place.heading), "${place.title} — $held", at)
        }

        val marked = question.markedOf(alike.asFlow(), MarkQuestion.Things.PLACES, state) ?: return null
        return marked.map { places[it.at] }
    }

    private fun put(step: PlannedStep, place: ListPlaces.Place, state: TurnState) {
        val text = ListPlaces.under(place.heading, step[ActionField.TEXT].orEmpty())
        state.turn.work.replace(step, step.copy(fields = step.fields + (ActionField.TEXT to text)))
    }

    private companion object {
        // Enough to tell what a list holds, as measured.
        const val LINES_SHOWN = 3
    }
}
