package app.notekea.core.memory.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.nameKeyOf

/**
 * What of the memory a turn is given, without a model call: every line while they fit in [MOST_BYTES]. Which of them
 * bear on the task is the model's to read: no measure of their words tells it in every language.
 */
object MemoryLines {
    // An eighth of the 8,192 tokens of the loop's prompt, about three bytes of any script a token: its reply, its tools
    // and the vault's names take over half, and what a turn finds needs the rest.
    const val MOST_BYTES = 3_000

    /** The step a turn shows for a line it went by. */
    const val MOVE = "memory"

    /** [lines] in their order, how the person likes answers and who they are the last to be left out. */
    fun given(lines: List<MemoryLine>): List<MemoryLine> {
        val (always, others) = lines.partition { it.section in ALWAYS }
        val ordered = always + others
        val sizes = ordered.runningFold(0) { total, line -> total + line.text.encodeToByteArray().size + 1 }
        val kept = ordered.filterIndexed { index, _ -> sizes[index + 1] <= MOST_BYTES }.toSet()

        return lines.filter { it in kept }
    }

    /** Those of [lines] that do not fit, which the person is told of: no line is left out in silence. */
    fun leftOut(lines: List<MemoryLine>): List<MemoryLine> = lines - given(lines).toSet()

    /** Whether [text] holds each word of [said], in any order. */
    fun says(text: String, said: String): Boolean {
        val words = TextFolder.words(text).toSet()
        val wanted = TextFolder.words(said)
        return wanted.isNotEmpty() && wanted.all { it in words }
    }

    /** Whether the note link [link] ("Goals", "Work/Goals.md") leads to the note at [path], any case. */
    fun isLinkTo(link: String, path: String): Boolean {
        val wanted = nameKeyOf(RelativePath.withoutMarkdownExtension(link))
        val bare = nameKeyOf(RelativePath.withoutMarkdownExtension(path))
        return if ('/' in wanted) bare == wanted else bare.substringAfterLast('/') == wanted
    }

    private val ALWAYS = setOf(MemorySection.ANSWERS, MemorySection.ABOUT)
}
