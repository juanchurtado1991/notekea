package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

fun interface FrameSource {
    suspend fun of(
        task: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        isChange: Boolean,
        near: List<RelativePath>,
        isScoped: Boolean,
        today: String?
    ): TaskFrame?

    companion object {
        val NONE = FrameSource { _, _, _, _, _, _, _, _ -> null }
    }
}
