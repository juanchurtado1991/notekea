package app.notekea.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.TextFolder

/** The names the person's memory gives the notes of a set: "Laura" is [[Laura Castro]] settles the two Lauras. */
internal object FrameMemory {
    /** The one note of [group] a name of the [memory] the task writes whole means; null when none does. */
    fun oneRememberedIn(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): FrameCandidates.Candidate? {
        // Accents folded on both sides, as the frame's words are: "Jose" is "José".
        val said = TextFolder.fold(task)

        return namedOf(group, memory)
            .filter { (name, _) -> wordsOf(name).containsMatchIn(said) }
            .map { (_, note) -> note }
            .distinct()
            .singleOrNull()
    }

    /** Each name of the [memory] that means a note of [group], with that note. */
    fun namedOf(
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): List<Pair<String, FrameCandidates.Candidate>> = memory
        .flatMap { it.names }
        .flatMap { named ->
            group
                .filter { MemoryLines.isLinkTo(named.note, it.path.value) }
                .map { named.said to it }
        }.distinct()

    // The memory's words as whole words of the task, accented letters too: "José" in "José's phone", not "Joséfina".
    private fun wordsOf(said: String): Regex {
        val words = Regex.escape(TextFolder.fold(said))
        return Regex("(?<!\\p{L})$words(?!\\p{L})")
    }
}
