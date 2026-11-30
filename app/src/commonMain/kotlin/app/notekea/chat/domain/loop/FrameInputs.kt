package app.notekea.chat.domain.loop

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * What a frame is built from, once the search is done: the [task], the notes the search [found], those that come
 * [first] (the memory's, the open note), the [memory] and the day. From them the frame is deterministic but for the
 * model's replies, so it can be replayed (`docs/loop-frame-plan.md`, step 1).
 */
data class FrameInputs(
    val task: String,
    val found: List<RelativePath>,
    val first: List<RelativePath>,
    val memory: List<MemoryLine>,
    val isChange: Boolean,
    val today: String?
) {
    companion object {
        /** The notes shown to the frame, in order. */
        fun pathsOf(inputs: FrameInputs, notes: Collection<NoteEntry>): List<RelativePath> =
            FrameCandidates.pathsOf(inputs.task, notes, inputs.found, inputs.first)

        /** The frame of [inputs], the notes' [texts] read. */
        suspend fun frameOf(
            framer: TaskFramer,
            inputs: FrameInputs,
            notes: Collection<NoteEntry>,
            texts: Map<RelativePath, String>
        ): TaskFrame? {
            val keys = notes.associate { note ->
                note.file.path to note.metadata.properties.map { it.key }
            }

            val candidates = FrameCandidates.of(
                task = inputs.task,
                paths = pathsOf(inputs = inputs, notes = notes),
                texts = texts,
                keys = keys
            )

            return framer.frameOf(
                task = inputs.task,
                candidates = candidates,
                memory = inputs.memory,
                isChange = inputs.isChange,
                today = inputs.today
            )
        }
    }
}
