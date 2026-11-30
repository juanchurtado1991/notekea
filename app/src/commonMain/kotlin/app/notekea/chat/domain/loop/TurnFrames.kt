package app.notekea.chat.domain.loop

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.core.domain.Outcome
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The frame of a turn (`docs/agent-frame.md`): the notes the task may be about, found by the code, and which of them
 * it means, said by the model ([TaskFramer]). The notes the memory names for the task's words and the open note come
 * first, then those the search finds for the task.
 */
class TurnFrames(
    private val framer: TaskFramer,
    private val passageSearch: PassageSearch,
    private val vaultGuide: VaultGuide
) : FrameSource {
    override suspend fun of(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        isChange: Boolean,
        openNote: RelativePath?,
        today: String?
    ): TaskFrame? {
        val inputs = inputsOf(task, vaultPath, notes, memory, isChange, openNote, today)
        val byPath = notes.associateBy { it.file.path }

        val shown = FrameInputs.pathsOf(inputs = inputs, notes = notes).mapNotNull {
            byPath[it]
        }

        val texts = vaultGuide.textsOf(vaultPath, shown)

        return FrameInputs.frameOf(framer = framer, inputs = inputs, notes = notes, texts = texts)
    }

    /** What the frame of [task] is built from: the notes the search finds, the memory's and the open note. */
    suspend fun inputsOf(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        isChange: Boolean,
        openNote: RelativePath?,
        today: String?
    ): FrameInputs {
        val found = passageSearch
            .excerpts(vaultPath, notes, task)
            .valueOrNull()
            .orEmpty()
            .map { it.note }
            .distinct()

        val first = rememberedOf(
            task = task,
            notes = notes,
            memory = memory
        ) + listOfNotNull(openNote)

        return FrameInputs(
            task = task,
            found = found,
            first = first,
            memory = memory,
            isChange = isChange,
            today = today
        )
    }

    // The notes the memory's lines link, for the lines whose words the task says: "my goals" is [[Work/Goals 2027]].
    private fun rememberedOf(
        task: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>
    ): List<RelativePath> = memory
        .flatMap { it.names }
        .filter { MemoryLines.says(text = task, said = it.said) }
        .mapNotNull { named ->
            val link = named.note.removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION).lowercase()

            notes
                .map { it.file.path }
                .firstOrNull {
                    val path = it.bare().lowercase()
                    if ('/' in link) path == link else it.nameWithoutExtension.lowercase() == link
                }
        }
}
