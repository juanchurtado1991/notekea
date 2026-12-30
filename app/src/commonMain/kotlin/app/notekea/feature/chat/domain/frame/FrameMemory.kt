package app.notekea.feature.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.files.TextFolder

internal object FrameMemory {
    fun oneRememberedIn(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): FrameCandidates.Candidate? {
        val said = TextFolder.fold(task)

        return namedOf(group, memory)
            .filter { (name, _) -> wordsOf(name).containsMatchIn(said) }
            .map { (_, note) -> note }
            .distinct()
            .singleOrNull()
    }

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

    // Accented letters count as word characters: "José" matches "José's phone", not "Joséfina".
    private fun wordsOf(said: String): Regex {
        val words = Regex.escape(TextFolder.fold(said))
        return Regex("(?<!\\p{L})$words(?!\\p{L})")
    }
}
