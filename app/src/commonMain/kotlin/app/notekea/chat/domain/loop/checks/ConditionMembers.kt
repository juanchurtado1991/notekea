package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameQuestions
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The last look before a change to every note a condition picks out ("tag the clients who owe"): the model chose the
 * notes at once; here each note it chose and each beside them in their folders is read alone and marked, and the code
 * compares. A choice the marks do not agree with is held once, the model told which notes meet the request.
 */
internal class ConditionMembers(
    llmEngine: LlmEngine,
    modelJson: ModelJson,
    private val vaultGuide: VaultGuide
) {
    private val asking = FrameQuestions(llmEngine = llmEngine, modelJson = modelJson)

    /** What the model is told when [call] proposes to change notes other than those meeting the request. */
    suspend fun heldOf(call: ToolCall, state: TurnState): String? {
        val isEvery = state.frame?.count == FrameCount.EVERY
        val isLooked = call.name != ProposeTool.NAME || LOOKED in state.told
        if (!isEvery || isLooked) return null
        val chosen = chosenOf(state = state) ?: return null
        val candidates = candidatesOf(chosen = chosen, state = state) ?: return null
        state.told += LOOKED
        val meeting = meetingOf(candidates = candidates, state = state) ?: return null
        val added = meeting - chosen
        val left = chosen - meeting
        val isAgreed = meeting.isEmpty() || (added.isEmpty() && left.isEmpty())
        return if (isAgreed) null else heldWith(meeting = meeting, left = left)
    }

    // The notes the proposal changes, when every change is to whole notes (a tag, a property); else none to look at.
    private fun chosenOf(state: TurnState): Set<RelativePath>? {
        val changes = state.turn.work.changes
        val isOnNotes = changes.isNotEmpty() && changes.all { it.kind.isOnNote }
        if (!isOnNotes) return null

        return changes
            .flatMap { it.notes }
            .mapNotNull { state.turn.noteNamed(name = it) }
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
    private suspend fun meetingOf(
        candidates: List<NoteEntry>,
        state: TurnState
    ): Set<RelativePath>? {
        val texts = vaultGuide.textsOf(vaultPath = state.turn.vaultPath, notes = candidates)
        val meeting = mutableSetOf<RelativePath>()

        candidates.forEach { note ->
            val path = note.file.path

            val meets = asking.meetsOf(
                task = state.task,
                name = path.value,
                text = texts[path].orEmpty(),
                memory = state.memory
            ) ?: return null

            if (meets) meeting += path
        }

        return meeting
    }

    private fun heldWith(meeting: Set<RelativePath>, left: Set<RelativePath>): String {
        val notLeft = if (left.isEmpty()) "" else " Not ${namesOf(paths = left)}: they do not."

        return "(Not proposed: read one by one, the notes that meet the request are ${namesOf(paths = meeting)}." +
            "$notLeft Make the change to those, each of them, then propose.)"
    }

    private fun namesOf(paths: Set<RelativePath>): String =
        paths.sortedBy { it.value }.joinToString(separator = "; ") { it.bare() }

    private companion object {
        const val LOOKED = "condition members"

        // One call a note: past this many, the look costs more than it saves.
        const val MOST_NOTES = 24
    }
}
