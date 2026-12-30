package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.files.RelativePath
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.turn.TurnTask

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
