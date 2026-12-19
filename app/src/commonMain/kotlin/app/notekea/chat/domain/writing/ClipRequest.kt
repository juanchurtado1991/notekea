package app.notekea.chat.domain.writing

/**
 * The request the app itself writes when the person answers its question of a page's links ([SectionAsked]), and the
 * same read back: one format, so nothing has to be read into words the app chose.
 */
object ClipRequest {
    private const val ONLY = "clip only "
    private const val CLIP = "clip "
    private const val LINKED = " with its linked pages"
    private const val EVERY = " with all its linked pages"
    private const val FULL = ", the whole documentation"
    private const val COUNT_FIRST = ", count first"

    private val WRITTEN = Regex(
        pattern = "$CLIP(\\S+)($LINKED|$EVERY)($FULL|, (\\d+) levels deep)?($COUNT_FIRST)?"
    )

    fun of(url: String, asked: ClipAsked): String {
        if (asked.isOnly) return "$ONLY$url"

        val depth = when {
            asked.depth >= ClipAsked.FULL_DEPTH -> FULL
            asked.depth > 1 -> ", ${asked.depth} levels deep"
            else -> ""
        }

        val linked = if (asked.isEvery) EVERY else LINKED
        val count = if (asked.isCounted) COUNT_FIRST else ""
        return "$CLIP$url$linked$depth$count"
    }

    /** What [request] asks when the app wrote it ([of]); null for the person's own words. */
    fun askedIn(request: String): ClipAsked? {
        val said = request.trim()
        val isOnly = said.startsWith(prefix = ONLY) && ' ' !in said.removePrefix(prefix = ONLY)
        if (isOnly) return ClipAsked(isOnly = true)

        val (_, linked, deep, levels, count) =
            WRITTEN.matchEntire(input = said)?.destructured ?: return null

        val depth = if (deep == FULL) ClipAsked.FULL_DEPTH else levels.toIntOrNull() ?: 1

        return ClipAsked(
            isSection = true,
            isEvery = linked == EVERY,
            isCounted = count.isNotEmpty(),
            depth = depth
        )
    }
}
