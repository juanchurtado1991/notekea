package app.notekea.feature.clips.domain.clip

import app.notekea.core.common.Outcome
import app.notekea.core.common.markdown.WebAddress
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.domain.article.Article
import app.notekea.feature.clips.domain.article.ArticleExtractor
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.MarkdownArticle
import app.notekea.feature.clips.domain.article.PageFetcher
import app.notekea.feature.clips.domain.article.PageVideos
import app.notekea.feature.clips.domain.section.SupportCheck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ClipWebPageUseCase(
    private val fetcher: PageFetcher,
    private val extractor: ArticleExtractor,
    private val llmEngine: LlmEngine,
    private val supportCheck: SupportCheck
) {
    operator fun invoke(url: String, withNotes: Boolean = true): Flow<ClipStep> = flow {
        emit(ClipStep.Fetching)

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
            return@flow emit(ClipStep.Done(clipOf(page, article, "")))
        }

        emit(ClipStep.Writing(article.title))
        val written = written(article)

        emit(ClipStep.Checking)

        val notes = written?.let { supportCheck.backed(it, article) }.orEmpty()

        emit(ClipStep.Done(clipOf(page, article, notes)))
    }

    private fun extractedOf(page: FetchedPage): Outcome<Article, PageProblem> {
        if (!MarkdownArticle.isMarkdown(page.html)) return extractor.extract(page)

        return MarkdownArticle.of(page.html)?.let { Outcome.Success(it) }
            ?: Outcome.Failure(PageProblem.NOT_ARTICLE)
    }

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

    // ".md" goes after a page's path only: after a bare host, "github.com.md" is another party's domain.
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
