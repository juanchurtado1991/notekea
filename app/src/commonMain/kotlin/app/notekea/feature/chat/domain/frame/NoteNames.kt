package app.notekea.feature.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine

internal class NoteNames(
    private val candidates: List<FrameCandidates.Candidate>,
    private val memory: List<MemoryLine>
) {
    fun isNamed(said: String): Boolean {
        val words = wordsOf(said)
        if (words.isEmpty()) return false

        val isRemembered = memory.flatMap { it.names }.any { isEachIn(words, wordsOf(it.said)) }

        return isRemembered || candidates.any { note ->
            val isWhole = words.size > 1 || isEachIn(wordsOf(note.path.nameWithoutExtension), words)
            isWhole && isEachIn(words, FrameGroups.titleOf(note))
        }
    }

    private fun wordsOf(text: String): Set<String> = FrameWords.of(text) + FrameWords.numbersOf(text)

    private fun isEachIn(words: Set<String>, written: Set<String>): Boolean =
        words.all { FrameWords.holds(written, it) }
}
