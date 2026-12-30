package app.notekea.core.memory.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.TextFolder

/** No model call: which lines bear on the task is the model's to judge, as no word measure works in every language. */
object MemoryLines {
    // About an eighth of the loop's 8,192-token prompt, at three bytes a token.
    const val MOST_BYTES = 3_000

    const val MOVE = "memory"

    fun given(lines: List<MemoryLine>): List<MemoryLine> {
        val (always, others) = lines.partition { it.section in ALWAYS }
        val ordered = always + others
        val sizes = ordered.runningFold(0) { total, line -> total + line.text.encodeToByteArray().size + 1 }
        val kept = ordered.filterIndexed { index, _ -> sizes[index + 1] <= MOST_BYTES }.toSet()

        return lines.filter { it in kept }
    }

    fun leftOut(lines: List<MemoryLine>): List<MemoryLine> = lines - given(lines).toSet()

    fun says(text: String, said: String): Boolean =
        TextFolder.words(said).isNotEmpty() && TextFolder.missingIn(text, said).isEmpty()

    fun isLinkTo(link: String, path: String): Boolean {
        val wanted = nameKeyOf(RelativePath.withoutMarkdownExtension(link))
        val bare = nameKeyOf(RelativePath.withoutMarkdownExtension(path))
        return if ('/' in wanted) bare == wanted else bare.substringAfterLast('/') == wanted
    }

    private val ALWAYS = setOf(MemorySection.ANSWERS, MemorySection.ABOUT)
}
