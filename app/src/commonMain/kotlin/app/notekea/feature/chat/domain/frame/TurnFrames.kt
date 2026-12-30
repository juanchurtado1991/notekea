package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.files.RelativePath
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.turn.TurnTask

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
