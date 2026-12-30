package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameQuestions
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.writing.NoteProperties

internal class ConditionMembers(
    llmEngine: LlmEngine,
    modelJson: ModelJson,
    private val vaultGuide: VaultGuide,
    private val oneOrMore: OneOrMore
) {
    private val asking = FrameQuestions(llmEngine, modelJson)

    suspend fun heldOf(state: TurnState): String? {
        val isEvery = state.frame?.count == FrameCount.EVERY
        if (!isEvery || state.told.has(Told.MEMBERS_CHOSEN)) return null

        val chosen = chosenOf(state) ?: return null

        if (oneOrMore.openIn(state).isNotEmpty()) return null
        val candidates = candidatesOf(chosen, state)

        if (candidates.size > MOST_NOTES) {
            state.told.add(Told.MEMBERS_TOO_MANY)
            return null
        }

        state.told.add(Told.MEMBERS_CHOSEN)

        val meeting = meetingOf(candidates, state) ?: return null

        val isAgreed = meeting.isEmpty() || meeting == chosen
        return if (isAgreed) null else heldWith(meeting, chosen - meeting)
    }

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

    private fun candidatesOf(chosen: Set<RelativePath>, state: TurnState): List<NoteEntry> {
        val folders = chosen.map { it.parent }.toSet()

        val beside = state.turn.looked.filter { note ->
            note.file.path.isMarkdown && note.file.path.parent in folders
        }

        val picked = state.turn.notes.filter { note ->
            note.file.path in chosen
        }

        return (picked + beside).distinctBy { it.file.path }
    }

    private suspend fun meetingOf(candidates: List<NoteEntry>, state: TurnState): Set<RelativePath>? {
        val texts = vaultGuide.textsOf(state.turn.vaultPath, candidates)
        val meeting = mutableSetOf<RelativePath>()

        candidates.forEach { note ->
            val path = note.file.path

            // Properties are included, or a note dated only in its frontmatter would not meet a date condition.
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
        const val MOST_NOTES = 24
    }
}
