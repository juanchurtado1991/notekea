package app.notekea.chat.domain.actions

/**
 * A web page is clipped only from an address the request writes: a clip step's URL the request does not hold is
 * replaced by the one it does, or left out when it holds several.
 */
internal object UrlsNamed {
    private val URL = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
    private const val TRAILING = ".,;:!?…"
    private val BRACKETS = mapOf(')' to '(', ']' to '[', '}' to '{')

    /**
     * The web addresses [text] writes, without the punctuation that ends its sentence: a closing bracket only when the
     * address does not open it ("(see https://x.com/a)", never ".../Kotlin_(programming_language)").
     */
    fun writtenIn(text: String): List<String> = URL
        .findAll(input = text)
        .map { withoutEnd(it.value) }
        .toList()

    /** Whether [text] is web addresses with no word beside them: what to read, not what to write. */
    fun isOnlyIn(text: String): Boolean = URL.containsMatchIn(text) && URL.replace(text, "").none { it.isLetter() }

    private tailrec fun withoutEnd(url: String): String {
        val last = url.lastOrNull() ?: return url
        val closes = url.count { it == last }

        val opens = url.count {
            it == BRACKETS[last]
        }

        val isEnd = last in TRAILING || (last in BRACKETS && closes > opens)
        return if (isEnd) withoutEnd(url.dropLast(1)) else url
    }

    /** The one of [written] that writes [url], a last "/" and its case aside, else the only one; null among several. */
    fun writtenAs(written: List<String>, url: String?): String? = written.firstOrNull {
        it.trimEnd('/').equals(url?.trimEnd('/'), true)
    } ?: written.singleOrNull()

    fun shaped(steps: List<PlannedStep>, request: String): List<PlannedStep> {
        val written = writtenIn(request)

        // A clip of no address the request writes, beside other steps, is a file of the vault taken for a page
        // ("a note from the PDF I pasted"): the other steps read it, and the clip is left out.
        val isFileClipped = written.isEmpty() && steps.any { it.kind != ActionKind.CLIP_URL }

        val kept = if (isFileClipped) {
            steps.filter { it.kind != ActionKind.CLIP_URL }
        } else {
            steps
        }

        return kept.map { step ->
            if (step.kind != ActionKind.CLIP_URL) return@map step

            val url = writtenAs(written, step[ActionField.URL])

            step.copy(
                fields = url?.let {
                    step.fields + (ActionField.URL to it)
                } ?: (step.fields - ActionField.URL)
            )
        }
    }
}
