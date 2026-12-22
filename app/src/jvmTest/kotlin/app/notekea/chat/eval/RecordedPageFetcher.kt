package app.notekea.chat.eval

import app.notekea.clips.domain.ClipError
import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageFetcher
import app.notekea.core.domain.Outcome
import java.io.File
import java.security.MessageDigest

/**
 * The web as the evaluation of `docs/agent-web.md` sees it: each address downloaded once by [real] and kept in
 * [folder], so the three models read the same pages and a later run reads none again. Kept out of the repository:
 * the pages are other people's text; with [isReplayOnly], an address not kept fails. [planted]: an exam's own pages.
 */
internal class RecordedPageFetcher(
    private val real: PageFetcher,
    private val folder: File,
    private val isReplayOnly: Boolean = false,
    private val planted: Map<String, String> = emptyMap()
) : PageFetcher {
    override suspend fun fetch(url: String): Outcome<FetchedPage, ClipError> {
        planted[url]?.let { html ->
            return Outcome.Success(FetchedPage(url, html))
        }

        val kept = File(folder, "${keyOf(url)}.page")

        if (kept.isFile) {
            val text = kept.readText()

            return Outcome.Success(
                FetchedPage(
                    text.substringBefore('\n'),
                    text.substringAfter('\n')
                )
            )
        }

        if (isReplayOnly) return Outcome.Failure(ClipError.Offline)

        val fetched = real.fetch(url)

        if (fetched is Outcome.Success) {
            folder.mkdirs()
            kept.writeText("${fetched.value.url}\n${fetched.value.html}")
        }

        return fetched
    }

    private fun keyOf(url: String): String = MessageDigest
        .getInstance("SHA-256")
        .digest(url.toByteArray())
        .joinToString(separator = "") { "%02x".format(it) }
        .take(KEY_CHARS)

    private companion object {
        const val KEY_CHARS = 32
    }
}
