package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.files.NoteEntry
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
        val members = FolderMembers.of(state) ?: return null
        if (oneOrMore.openIn(state).isNotEmpty() || !members.isReadable) return null

        state.told.add(Told.MEMBERS_CHOSEN)

        val chosen = members.chosen
        val meeting = meetingOf(members.candidates, state) ?: return null

        val isAgreed = meeting.isEmpty() || meeting == chosen
        return if (isAgreed) null else heldWith(meeting, chosen - meeting)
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
}
