package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * What a frame is built from, once the search is done: the [task], the notes the search [found], those that come
 * [first] (what the person chose, the memory's, then the [near] ones: open, or the last answer's), the [memory] and
 * the day. The frame they build is deterministic but for the model's replies, so it replays.
 */
data class FrameInputs(
    val task: TurnTask,
    val found: List<RelativePath>,
    val first: List<RelativePath>,
    val memory: List<MemoryLine>,
    val isChange: Boolean,
    val today: String?,
    val near: List<RelativePath> = emptyList()
) {
    companion object {
        /** The notes shown to the frame, in order. */
        fun pathsOf(inputs: FrameInputs, notes: Collection<NoteEntry>): List<RelativePath> = FrameCandidates.pathsOf(
            inputs.task.own,
            notes,
            inputs.found,
            inputs.first,
            inputs.today,
            inputs.task.request
        )

        /** The frame of [inputs], the texts of the notes shown read by [textsOf]. */
        suspend fun frameOf(
            framer: TaskFramer,
            inputs: FrameInputs,
            notes: Collection<NoteEntry>,
            textsOf: suspend (shown: List<NoteEntry>) -> Map<RelativePath, String>
        ): TaskFrame? {
            val shown = pathsOf(inputs, notes)

            // Past the few the model is shown, every note the task names: the one meant is never cut unseen.
            val paths = (shown + FrameCandidates.namedOf(inputs.task.own, notes)).distinct()
            val byPath = notes.associateBy { it.file.path }

            val candidates = FrameCandidates
                .of(task = inputs.task.own, paths = paths, texts = textsOf(paths.mapNotNull { byPath[it] }))
                .map { it.copy(isTalkedAbout = it.path in inputs.near, isShown = it.path in shown) }

            return framer.frameOf(
                inputs.task,
                candidates,
                inputs.memory,
                inputs.isChange,
                inputs.today
            )
        }
    }
}
