package app.notekea.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine

/** The names a request may say a note by: those of the [candidates], and those the person's [memory] gives. */
internal class NoteNames(
    private val candidates: List<FrameCandidates.Candidate>,
    private val memory: List<MemoryLine>
) {
    /**
     * Whether [said] is a name as it is, with no word in it to leave out: a name of the memory writes every word, or
     * the path and the title of one note do. Of one note: Shed and Meeting notes write "the shed note" only together.
     * One word alone must be the whole name of the note, as "esa nota" is not Nota rápida. False when no word could
     * name one: "it".
     */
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
