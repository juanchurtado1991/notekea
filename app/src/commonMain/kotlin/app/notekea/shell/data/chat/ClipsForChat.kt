package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.feature.chat.domain.writing.PageProgress
import app.notekea.feature.chat.domain.writing.PageReader
import app.notekea.feature.chat.domain.writing.SectionAsked
import app.notekea.feature.chat.domain.writing.WebPageClipper
import app.notekea.feature.clips.domain.article.ArticleExtractor
import app.notekea.feature.clips.domain.article.PageFetcher
import app.notekea.feature.clips.domain.clip.ClipStep
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.clip.WebClipNote
import app.notekea.feature.clips.domain.section.ClipSectionUseCase
import app.notekea.feature.clips.domain.section.DescribeSectionUseCase
import app.notekea.feature.clips.domain.section.FindSectionUseCase
import app.notekea.feature.clips.domain.section.SectionLinks
import app.notekea.feature.clips.domain.section.SectionStep
import app.notekea.feature.clips.domain.section.WebClipSection
import kotlin.time.Clock

class ClipsForChat(
    private val clipWebPage: ClipWebPageUseCase,
    private val findSection: FindSectionUseCase,
    private val clipSection: ClipSectionUseCase,
    private val describeSection: DescribeSectionUseCase,
    private val fetcher: PageFetcher,
    private val extractor: ArticleExtractor,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) : WebPageClipper,
    PageReader {
    override suspend fun read(url: String): Outcome<String, PageProblem> {
        val page = when (val fetched = fetcher.fetch(url)) {
            is Outcome.Success -> fetched.value
            is Outcome.Failure -> return Outcome.Failure(fetched.error)
        }

        return when (val article = extractor.extract(page)) {
            is Outcome.Success -> Outcome.Success("${article.value.title}\n\n${article.value.text}")
            is Outcome.Failure -> Outcome.Failure(article.error)
        }
    }

    override suspend fun clip(url: String): Outcome<NoteDraft, PageProblem> {
        var last: ClipStep = ClipStep.Fetching
        clipWebPage(url = url).collect { last = it }

        return when (val step = last) {
            is ClipStep.Done -> {
                Outcome.Success(
                    NoteDraft(
                        WebClipNote.pathOf(step.clip.title),
                        WebClipNote.textOf(step.clip, CalendarDate.today(localCalendar, clock).iso)
                    )
                )
            }

            is ClipStep.Failed -> {
                Outcome.Failure(step.error)
            }

            else -> {
                Outcome.Failure(PageProblem.REFUSED)
            }
        }
    }

    override suspend fun sectionOf(
        url: String,
        language: String?
    ): Outcome<SectionAsked, PageProblem> = when (val found = findSection(url)) {
        is Outcome.Success -> {
            Outcome.Success(
                SectionAsked(
                    url,
                    found.value.prefix,
                    found.value.urls.size,
                    found.value.more,
                    canGoDeeper = found.value.canGoDeeper,
                    isIndex = found.value.isIndex,
                    isOtherSubjects = found.value.isOtherSubjects,
                    summary = found
                        .value
                        .urls
                        .takeIf { it.isNotEmpty() }
                        ?.let { describeSection(found.value, language) }
                )
            )
        }

        is Outcome.Failure -> {
            Outcome.Failure(found.error)
        }
    }

    private var scanned: Triple<String, Int, SectionLinks>? = null

    private suspend fun scan(
        url: String,
        depth: Int,
        onProgress: suspend (PageProgress) -> Unit
    ): Outcome<SectionLinks, PageProblem> {
        scanned
            ?.takeIf {
                it.first == url && it.second == depth
            }?.let {
                return Outcome.Success(it.third)
            }

        val isFull = depth >= SectionLinks.FULL_DEPTH

        val most = if (isFull) SectionLinks.MAX_FULL_PAGES else SectionLinks.MAX_DEEP_PAGES

        val found = findSection(url, depth, most) {
            onProgress(PageProgress(found = it))
        }

        val links = when (found) {
            is Outcome.Success -> found.value
            is Outcome.Failure -> return found
        }

        val every = links.everyPage().most(most)

        return Outcome.Success(if (isFull) every else links)
    }

    override suspend fun counted(
        url: String,
        depth: Int,
        onProgress: suspend (PageProgress) -> Unit
    ): Outcome<SectionAsked, PageProblem> = when (
        val found = scan(
            url,
            depth,
            onProgress
        )
    ) {
        is Outcome.Success -> {
            scanned = Triple(url, depth, found.value)

            Outcome.Success(
                SectionAsked(
                    url,
                    found.value.prefix,
                    found.value.urls.size,
                    found.value.more,
                    depth = depth,
                    isCounted = true
                )
            )
        }

        is Outcome.Failure -> {
            Outcome.Failure(found.error)
        }
    }

    override suspend fun clipSection(
        url: String,
        isEvery: Boolean,
        depth: Int,
        onProgress: suspend (PageProgress) -> Unit
    ): Outcome<List<NoteDraft>, PageProblem> {
        val found = scan(url, depth, onProgress)

        scanned = null

        val links = when (found) {
            is Outcome.Success -> if (isEvery) found.value.everyPage() else found.value
            is Outcome.Failure -> return Outcome.Failure(found.error)
        }

        var last: SectionStep? = null

        clipSection(
            url = url,
            links = links,
            withNotes = links.urls.size <= SectionAsked.MOST_SUMMARIZED
        ).collect { step ->
            last = step

            if (step is SectionStep.Clipping) {
                onProgress(PageProgress(step.done, step.total, step.url))
            }
        }

        return when (val step = last) {
            is SectionStep.Done -> {
                Outcome.Success(
                    WebClipSection
                        .notesOf(
                            done = step.copy(summary = describeSection(links)),
                            today = CalendarDate.today(localCalendar, clock).iso,
                            levels = depth
                        ).map { (path, text) -> NoteDraft(path, text) }
                )
            }

            is SectionStep.Failed -> {
                Outcome.Failure(step.error)
            }

            else -> {
                Outcome.Failure(PageProblem.REFUSED)
            }
        }
    }
}
