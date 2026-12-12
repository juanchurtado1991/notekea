package app.notekea.chat.domain.plan

/**
 * A note written from pages links to them by their own address: the model retyped one as `…-a-lisbo.html`, and the
 * link led nowhere (the live web suite, 2026-12-12). An address a few letters off a page's is set back to it.
 */
internal object PageLinks {
    /** [text] with each web address near one cited in [cited], but not it, replaced by that one. */
    fun kept(text: String, cited: List<String>): String {
        val addresses = cited.flatMap { citation ->
            ADDRESS.findAll(input = citation).map { it.value }
        }.distinct()

        if (addresses.isEmpty()) return text

        return ADDRESS.replace(input = text) { found ->
            val written = found.value
            val nearest = addresses.minBy { distance(one = written, other = it) }

            // Far from every page it is another address, the model's own: left as it is written.
            val isRetyped = distance(
                one = written,
                other = nearest
            ) <= nearest.length / RETYPED_PART

            if (isRetyped) nearest else written
        }
    }

    // The letters to add, drop or change to turn one into the other.
    private fun distance(one: String, other: String): Int {
        var previous = IntArray(size = other.length + 1) { it }

        for (i in one.indices) {
            val current = IntArray(size = other.length + 1)
            current[0] = i + 1

            for (j in other.indices) {
                val changed = previous[j] + if (one[i] == other[j]) 0 else 1
                current[j + 1] = minOf(changed, previous[j + 1] + 1, current[j] + 1)
            }

            previous = current
        }

        return previous[other.length]
    }

    // A web address, without the brackets around it or the stop after it.
    private val ADDRESS = Regex(pattern = "https?://[^\\s<>()\\[\\]]*[^\\s<>()\\[\\].,;:!?'\"]")

    // An address is retyped when at most a tenth of it differs from the page's.
    private const val RETYPED_PART = 10
}
