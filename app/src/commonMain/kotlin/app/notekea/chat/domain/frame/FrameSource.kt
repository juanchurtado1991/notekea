package app.notekea.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Where a turn's frame comes from: [TurnFrames] in the app, which asks the model; a fixed frame in a test, which needs
 * no second reply from its fake model; [NONE] is no frame. [isChange]: the task changes notes, so which entry it is
 * about is looked for too. [near]: the open note, the last answer's notes. [isScoped]: the task was asked of a note or
 * a folder, whose notes alone are given. [days]: the day it is asked on and those it names.
 */
fun interface FrameSource {
    suspend fun of(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        isChange: Boolean,
        near: List<RelativePath>,
        isScoped: Boolean,
        days: AskedDays
    ): TaskFrame?

    companion object {
        /** No frame: nothing is held back for one. */
        val NONE = FrameSource { _, _, _, _, _, _, _, _ -> null }
    }
}
