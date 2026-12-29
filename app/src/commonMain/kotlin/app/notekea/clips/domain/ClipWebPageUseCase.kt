package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Clips a web page the user named: downloads it, takes out its article, and keeps the model's notes only where the
 * article backs them ([SupportCheck]); without a model the article is clipped alone.
 */
class ClipWebPageUseCase(
    private val fetcher: PageFetcher,
    private val extractor: ArticleExtractor,
    private val llmEngine: LlmEngine,
    private val supportCheck: SupportCheck
) {
    /** The clip of the page at [url]; without [withNotes] only its article, as an update of a clipped note needs. */
    operator fun invoke(url: String, withNotes: Boolean = true): Flow<ClipStep> = flow {
        emit(ClipStep.Fetching)

        // The page's Markdown copy first (a docs site's "page.md"): its text without menus; else the page itself.
        val copy = markdownOf(url.trim())

        val page = copy?.first ?: when (val fetched = fetcher.fetch(url.trim())) {
            is Outcome.Success -> fetched.value
            is Outcome.Failure -> return@flow emit(ClipStep.Failed(fetched.error))
        }

        val article = copy?.second ?: when (val extracted = extractedOf(page)) {
            is Outcome.Success -> extracted.value
            is Outcome.Failure -> return@flow emit(ClipStep.Failed(extracted.error))
        }

        val hasModel = withNotes && llmEngine.readiness() is Outcome.Success

        if (!hasModel) {
            return@flow emit(
                ClipStep.Done(
                    clipOf(page, article, "")
                )
            )
        }

        emit(ClipStep.Writing(article.title))
        val written = written(article)

        emit(ClipStep.Checking)

        val notes = written?.let { supportCheck.backed(it, article) }.orEmpty()

        emit(
            ClipStep.Done(
                clipOf(page, article, notes)
            )
        )
    }

    // A page served as Markdown (an llms.txt entry) is read as such; a web page goes to the extractor.
    private fun extractedOf(page: FetchedPage): Outcome<Article, PageProblem> {
        if (!MarkdownArticle.isMarkdown(page.html)) return extractor.extract(page)

        return MarkdownArticle.of(page.html)?.let { Outcome.Success(it) }
            ?: Outcome.Failure(PageProblem.NOT_ARTICLE)
    }

    // "https://x.com/docs/a" read from "https://x.com/docs/a.md" when the site serves one; null when it does not.
    private suspend fun markdownOf(url: String): Pair<FetchedPage, Article>? {
        val isCopy = COPIED.containsMatchIn(url)
        val isFile = FILE.containsMatchIn(url.substringAfterLast('/'))
        val isOtherFile = isFile && !url.endsWith(".html")

        val isNoPage =
            isCopy ||
                isOtherFile ||
                !hasPagePath(url)

        if (isNoPage) {
            return null
        }

        val copy = url.trimEnd('/').removeSuffix(suffix = ".html") + ".md"
        val fetched = fetcher.fetch(copy).valueOrNull() ?: return null
        if (!MarkdownArticle.isMarkdown(fetched.html)) return null
        val article = MarkdownArticle.of(fetched.html) ?: return null
        return fetched.copy(url = url) to article
    }

    // The code review of 2026-12-11: ".md" goes after a page's path, never after the host. A site's root
    // ("https://github.com/") has none, and its copy "https://github.com.md" was another party's domain.
    private fun hasPagePath(url: String): Boolean {
        val schemeEnd = url.indexOf(SCHEME_END)
        val authorityStart = if (schemeEnd < 0) 0 else schemeEnd + SCHEME_END.length
        val pathStart = url.indexOf('/', authorityStart)
        if (pathStart < 0) return false

        return WebAddress
            .withoutFragment(address = url.substring(pathStart))
            .substringBefore(delimiter = '?')
            .trim('/')
            .isNotEmpty()
    }

    // The model's notes, or none when it failed: the article is still worth keeping.
    private suspend fun written(article: Article): String? = ModelQuestion
        .replyOf(
            llmEngine,
            ClipPrompt.messages(article),
            GenerationOptions(MAX_TOKENS, 0f)
        )?.trim()
        ?.takeIf { it.isNotEmpty() }

    private fun clipOf(page: FetchedPage, article: Article, notes: String) = WebClip(
        page.url,
        article.title,
        notes,
        article,
        PageVideos.of(page.html),
        page.isWhole
    )

    private companion object {
        const val MAX_TOKENS = 700
        const val SCHEME_END = "://"
        val COPIED = Regex("\\.(md|txt)$", RegexOption.IGNORE_CASE)
        val FILE = Regex("\\.[a-z0-9]{2,5}$", RegexOption.IGNORE_CASE)
    }
}
