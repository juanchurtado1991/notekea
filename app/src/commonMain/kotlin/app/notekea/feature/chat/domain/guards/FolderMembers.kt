package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnState

/** The notes a request of every one of a kind changes, with those looked at beside them, until they are read. */
internal class FolderMembers private constructor(
    val chosen: Set<RelativePath>,
    val candidates: List<NoteEntry>,
    private val isListed: Boolean
) {
    val isReadable: Boolean = candidates.size <= MOST_NOTES

    val areOthersUnread: Boolean
        get() =
            !isReadable && !isListed && candidates.any { it.file.path !in chosen }

    companion object {
        private const val MOST_NOTES = 24

        fun of(state: TurnState): FolderMembers? {
            val isEvery = state.frame?.count == FrameCount.EVERY
            if (!isEvery || state.told.has(Told.MEMBERS_CHOSEN)) return null

            return chosenOf(state)?.let { FolderMembers(it, candidatesOf(it, state), it in state.turn.listed) }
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
    }
}
