package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * A note written from pages links them by their own address, since one the model retypes leads nowhere; an address a
 * few letters off a page's is set back to it.
 */
internal object PageLinks {
    /**
     * [text] with each web address that no page holds, but is a tenth or less off one of [pages], set back to it; never
     * in a code block.
     */
    fun kept(text: String, pages: List<ReadPage>): String {
        if (pages.isEmpty()) return text
        val fences = FenceTracker()

        return text.split('\n').joinToString("\n") { line ->
            if (fences.read(line)) line else keptIn(line, pages)
        }
    }

    private fun keptIn(text: String, pages: List<ReadPage>): String {
        // A page's link wrapped as a note's, "[[site](address)]", is the page's link alone.
        val unwrapped = WRAPPED.replace(text, "$1")

        return ADDRESS.replace(unwrapped) { found ->
            val written = found.value

            // An address a page writes, a link to its next page say, is one the model copied, not retyped.
            val isCopied = pages.any {
                written == it.address || it.text.contains(written)
            }

            if (isCopied) return@replace written

            val nearest = pages
                .map {
                    it.address to distance(written, it.address)
                }.minBy { it.second }

            val isRetyped = nearest.second <= nearest.first.length / RETYPED_PART
            if (isRetyped) nearest.first else written
        }
    }

    // The letters to add, drop or change to turn one into the other; past the most a retyping changes, that most + 1.
    private fun distance(one: String, other: String): Int {
        val most = other.length / RETYPED_PART
        if (kotlin.math.abs(one.length - other.length) > most) return most + 1

        var previous = IntArray(other.length + 1) { it }

        for (i in one.indices) {
            val current = IntArray(other.length + 1)
            current[0] = i + 1

            for (j in other.indices) {
                val changed = previous[j] + if (one[i] == other[j]) 0 else 1
                current[j + 1] = minOf(changed, previous[j + 1] + 1, current[j] + 1)
            }

            previous = current
        }

        return previous[other.length]
    }

    /** A web address, without the brackets, quotes or marks around it (`code`, **bold**, a table's |) or the stop. */
    val ADDRESS = Regex("https?://[^\\s<>()\\[\\]`|]*[^\\s<>()\\[\\]`|*~_.,;:!?'\"]")

    private val WRAPPED = Regex("\\[(${MarkdownPatterns.WEB_LINK.pattern})]")

    // An address is retyped when at most a tenth of it differs from the page's.
    private const val RETYPED_PART = 10
}
