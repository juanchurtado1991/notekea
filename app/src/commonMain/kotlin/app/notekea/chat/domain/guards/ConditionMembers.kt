package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The last look before a change to every note a condition picks out ("tag the clients who owe"): each note beside those
 * chosen in their folders is read alone and marked, and the code compares. A choice the marks disagree with is held
 * once.
 */
internal class ConditionMembers(
    llmEngine: LlmEngine,
    modelJson: ModelJson,
    private val vaultGuide: VaultGuide,
    private val oneOrMore: OneOrMore
) {
    private val asking = FrameQuestions(llmEngine, modelJson)

    /** What the model is told when the notes the turn proposes to change are not those that meet the request. */
    suspend fun heldOf(state: TurnState): String? {
        val isEvery = state.frame?.count == FrameCount.EVERY
        if (!isEvery || state.told.has(Told.MEMBERS_CHOSEN)) return null

        val chosen = chosenOf(state) ?: return null

        // A request of one of them picks no several out: the person is asked which.
        if (oneOrMore.openIn(state).isNotEmpty()) return null
        val candidates = candidatesOf(chosen, state) ?: return null
        state.told.add(Told.MEMBERS_CHOSEN)

        val meeting = meetingOf(candidates, state) ?: return null

        val isAgreed = meeting.isEmpty() || meeting == chosen
        return if (isAgreed) null else heldWith(meeting, chosen - meeting)
    }

    // The notes the proposal changes, when every change is to whole notes (a tag, a property); else none to look at.
    private fun chosenOf(state: TurnState): Set<RelativePath>? {
        val changes = state.turn.work.changes
        val isOnNotes = changes.isNotEmpty() && changes.all { it.kind.isOnNote }
        if (!isOnNotes) return null

        return changes
            .flatMap { it.notes }
            .mapNotNull { state.turn.noteNamed(it) }
            .toSet()
            .takeIf { it.isNotEmpty() }
    }

    // The chosen notes and those beside them in their folders, which the condition could pick out as well; none when
    // there are more than can be read one by one.
    private fun candidatesOf(chosen: Set<RelativePath>, state: TurnState): List<NoteEntry>? {
        val folders = chosen.map { it.parent }.toSet()

        val beside = state.turn.looked.filter { note ->
            note.file.path.isMarkdown && note.file.path.parent in folders
        }

        // The chosen are read whatever the chat's scope: each is said to meet the request or not.
        val picked = state.turn.notes.filter { note ->
            note.file.path in chosen
        }

        return (picked + beside)
            .distinctBy { it.file.path }
            .takeIf { it.size <= MOST_NOTES }
    }

    // The candidates the model says meet the request, each read alone; null when a reply cannot be read.
    private suspend fun meetingOf(candidates: List<NoteEntry>, state: TurnState): Set<RelativePath>? {
        val texts = vaultGuide.textsOf(state.turn.vaultPath, candidates)
        val meeting = mutableSetOf<RelativePath>()

        candidates.forEach { note ->
            val path = note.file.path

            // Its properties with its text, as a read gives them: shown its text alone, a note whose date and meeting
            // tag are in its frontmatter is no meeting of October.
            val properties = NoteProperties.of(note)

            val text = (properties + texts[path].orEmpty()).joinToString("\n")

            val meets = asking.meetsOf(
                state.task.text,
                path.value,
                text,
                state.memory
            ) ?: return null

            if (meets) meeting += path
        }

        return meeting
    }

    private fun heldWith(meeting: Set<RelativePath>, left: Set<RelativePath>): String {
        val notLeft = if (left.isEmpty()) "" else " Not ${namesOf(left)}: they do not."

        return "(Not proposed: read one by one, the notes that meet the request are ${namesOf(meeting)}." +
            "$notLeft Make the change to those, each of them, then propose.)"
    }

    private fun namesOf(paths: Set<RelativePath>): String = paths.sortedBy { it.value }.joinToString("; ") { it.bare() }

    private companion object {
        // One call a note: past this many, the look costs more than it saves.
        const val MOST_NOTES = 24
    }
}
