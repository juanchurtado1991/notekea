package app.notekea.chat.domain.actions

/**
 * A web page is clipped only from an address the request writes (`GUIDELINES.md` §13): a clip step's URL that the
 * request does not hold is replaced by the one it does, or left out, so the card asks for it; a request that names
 * an address and asks nothing else of the vault is a clip of it.
 */
internal object UrlsNamed {
    private val URL = Regex(pattern = "https?://[^\\s<>\"']+", option = RegexOption.IGNORE_CASE)
    private const val TRAILING = ".,;:!?…"
    private val BRACKETS = mapOf(')' to '(', ']' to '[', '}' to '{')

    /**
     * The web addresses [text] writes, without the punctuation that ends its sentence: a closing bracket only when the
     * address does not open it ("(see https://x.com/a)", never ".../Kotlin_(programming_language)").
     */
    fun writtenIn(text: String): List<String> = URL
        .findAll(input = text)
        .map { withoutEnd(url = it.value) }
        .toList()

    private tailrec fun withoutEnd(url: String): String {
        val last = url.lastOrNull() ?: return url
        val closes = url.count { it == last }

        val opens = url.count {
            it == BRACKETS[last]
        }

        val isEnd = last in TRAILING || (last in BRACKETS && closes > opens)
        return if (isEnd) withoutEnd(url = url.dropLast(n = 1)) else url
    }

    fun shaped(steps: List<PlannedStep>, request: String): List<PlannedStep> {
        val written = writtenIn(text = request)

        val isClip = steps.any { it.kind == ActionKind.CLIP_URL }

        val isQuestion = steps.none { it.kind.isConfirmed }

        val isAskedOfPage =
            !isClip &&
                isQuestion &&
                written.isNotEmpty()

        if (isAskedOfPage) {
            return listOf(
                PlannedStep(
                    kind = ActionKind.CLIP_URL,
                    fields = mapOf(ActionField.URL to written.first())
                )
            )
        }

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

            val url = step[ActionField.URL]?.takeIf {
                it in written
            } ?: written.firstOrNull()

            step.copy(
                fields = url?.let {
                    step.fields + (ActionField.URL to it)
                } ?: (step.fields - ActionField.URL)
            )
        }
    }
}
