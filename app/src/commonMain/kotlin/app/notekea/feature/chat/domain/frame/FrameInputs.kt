package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.files.RelativePath
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.turn.TurnTask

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
        fun pathsOf(inputs: FrameInputs, notes: Collection<NoteEntry>): List<RelativePath> = FrameCandidates.pathsOf(
            inputs.task.own,
            notes,
            inputs.found,
            inputs.first,
            inputs.today,
            inputs.task.request,
            inputs.task.spoken
        )

        suspend fun frameOf(
            framer: TaskFramer,
            inputs: FrameInputs,
            notes: Collection<NoteEntry>,
            textsOf: suspend (shown: List<NoteEntry>) -> Map<RelativePath, String>
        ): TaskFrame? {
            val shown = pathsOf(inputs, notes)

            // Every note the task names is added past the shown ones, so the one meant is never cut unseen.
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
