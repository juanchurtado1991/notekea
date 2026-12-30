package app.notekea.feature.chat.domain.actions

internal object UrlsNamed {
    private val URL = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
    private const val TRAILING = ".,;:!?…"
    private val BRACKETS = mapOf(')' to '(', ']' to '[', '}' to '{')

    fun writtenIn(text: String): List<String> = URL
        .findAll(input = text)
        .map { withoutEnd(it.value) }
        .toList()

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

    fun writtenAs(written: List<String>, url: String?): String? = written.firstOrNull {
        it.trimEnd('/').equals(url?.trimEnd('/'), true)
    } ?: written.singleOrNull()

    fun shaped(steps: List<PlannedStep>, request: String): List<PlannedStep> {
        val written = writtenIn(request)

        // A clip with no written address, beside other steps, is a vault file taken for a page, so it is left out.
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
