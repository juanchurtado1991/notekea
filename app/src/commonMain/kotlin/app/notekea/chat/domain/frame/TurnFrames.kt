package app.notekea.chat.domain.frame

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The frame of a turn: the notes the task may be about, found by the code, and which of them it means
 * ([TaskFramer]). The notes the person chose, those the memory names for the task's words and those [near] it (the
 * open note, the last answer's) come first, then those the search finds for the task.
 */
class TurnFrames(
    private val framer: TaskFramer,
    private val passageSearch: PassageSearch,
    private val vaultGuide: VaultGuide
) : FrameSource {
    override suspend fun of(
        task: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        isChange: Boolean,
        near: List<RelativePath>,
        isScoped: Boolean,
        today: String?
    ): TaskFrame? {
        val inputs = inputsOf(task, vaultPath, notes, memory, isChange, near, today, isScoped)

        return FrameInputs.frameOf(framer, inputs, notes) { shown ->
            vaultGuide.textsOf(vaultPath, shown)
        }
    }

    /** What the frame of [task] is built from: the notes the search finds, the memory's and those [near] it. */
    suspend fun inputsOf(
        task: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        isChange: Boolean,
        near: List<RelativePath>,
        today: String?,
        isScoped: Boolean = false
    ): FrameInputs {
        val found = passageSearch
            .excerpts(vaultPath, notes, task.own, isScoped)
            .valueOrNull()
            .orEmpty()
            .map { it.note }

        val chosen = task.choices.mapNotNull { it.chosen?.note }
        val first = chosen + rememberedOf(notes, memory) { MemoryLines.says(task.own, it) } + near

        // A name said with other small words ("my garden budget"): its note is shown, after those the task names.
        val words = FrameWords.of(task.own)

        val alike = rememberedOf(notes, memory) { said ->
            FrameWords.of(said).any { FrameWords.holds(words, it) }
        }

        return FrameInputs(
            task,
            (alike + found).distinct(),
            first,
            memory,
            isChange,
            today,
            near
        )
    }

    // The notes the memory's lines link, for the names that are said: "my goals" is [[Work/Goals 2027]].
    private fun rememberedOf(
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        isSaid: (name: String) -> Boolean
    ): List<RelativePath> = memory
        .flatMap { it.names }
        .filter { isSaid(it.said) }
        .mapNotNull { named ->
            notes
                .map { it.file.path }
                .firstOrNull { MemoryLines.isLinkTo(named.note, it.value) }
        }
}
