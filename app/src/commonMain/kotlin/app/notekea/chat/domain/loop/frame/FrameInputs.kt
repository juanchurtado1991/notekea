package app.notekea.chat.domain.loop.frame

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * What a frame is built from, once the search is done: the [task], the notes the search [found], those that come
 * [first] (the memory's, then the [near] ones: open, or the last answer's), the [memory] and the day. From them the
 * frame is deterministic but for the model's replies, so it can be replayed (`docs/loop-frame-plan.md`, step 1).
 */
data class FrameInputs(
    val task: String,
    val found: List<RelativePath>,
    val first: List<RelativePath>,
    val memory: List<MemoryLine>,
    val isChange: Boolean,
    val today: String?,
    val near: List<RelativePath> = emptyList()
) {
    companion object {
        /** The notes shown to the frame, in order. */
        fun pathsOf(inputs: FrameInputs, notes: Collection<NoteEntry>): List<RelativePath> =
            FrameCandidates.pathsOf(inputs.task, notes, inputs.found, inputs.first)

        /** The frame of [inputs], the texts of the notes shown read by [textsOf]. */
        suspend fun frameOf(
            framer: TaskFramer,
            inputs: FrameInputs,
            notes: Collection<NoteEntry>,
            textsOf: suspend (shown: List<NoteEntry>) -> Map<RelativePath, String>
        ): TaskFrame? {
            val paths = pathsOf(inputs = inputs, notes = notes)
            val byPath = notes.associateBy { it.file.path }

            val shown = paths.mapNotNull {
                byPath[it]
            }

            val keys = shown.associate { note ->
                note.file.path to note.metadata.properties.map { it.key }
            }

            val candidates = FrameCandidates
                .of(task = inputs.task, paths = paths, texts = textsOf(shown), keys = keys)
                .map { it.copy(isTalkedAbout = it.path in inputs.near) }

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
