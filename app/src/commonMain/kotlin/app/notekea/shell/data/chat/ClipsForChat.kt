package app.notekea.shell.data.chat

import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.domain.writing.PageProblem
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.PageReader
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.clips.domain.ArticleExtractor
import app.notekea.clips.domain.ClipError
import app.notekea.clips.domain.ClipSectionUseCase
import app.notekea.clips.domain.ClipStep
import app.notekea.clips.domain.ClipWebPageUseCase
import app.notekea.clips.domain.DescribeSectionUseCase
import app.notekea.clips.domain.FindSectionUseCase
import app.notekea.clips.domain.PageFetcher
import app.notekea.clips.domain.SectionLinks
import app.notekea.clips.domain.SectionStep
import app.notekea.clips.domain.WebClipNote
import app.notekea.clips.domain.WebClipSection
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import kotlin.time.Clock

/** The chat's [WebPageClipper] and [PageReader], made of the clips feature (4.4): pages clipped, or only read. */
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
    /** A page's article for agent mode (4.7): downloaded and taken out, no notes written. */
    override suspend fun read(url: String): Outcome<String, PageProblem> {
        val page = when (val fetched = fetcher.fetch(url)) {
            is Outcome.Success -> fetched.value
            is Outcome.Failure -> return Outcome.Failure(problemOf(fetched.error))
        }

        return when (val article = extractor.extract(page)) {
            is Outcome.Success -> Outcome.Success("${article.value.title}\n\n${article.value.text}")
            is Outcome.Failure -> Outcome.Failure(problemOf(article.error))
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
                        WebClipNote.textOf(step.clip, today())
                    )
                )
            }

            is ClipStep.Failed -> {
                Outcome.Failure(problemOf(step.error))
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
            Outcome.Failure(problemOf(found.error))
        }
    }

    // The pages a count found, kept for the clip the person then confirms: a documentation is not read twice.
    private var scanned: Triple<String, Int, SectionLinks>? = null

    private suspend fun scan(
        url: String,
        depth: Int,
        onProgress: suspend (PageProgress) -> Unit
    ): Outcome<SectionLinks, ClipError> {
        scanned
            ?.takeIf {
                it.first == url && it.second == depth
            }?.let {
                return Outcome.Success(it.third)
            }

        val isFull = depth >= SectionLinks.FULL_DEPTH

        val most = if (isFull) SectionLinks.MAX_FULL_PAGES else SectionLinks.MAX_DEEP_PAGES

        val found = findSection(
            url,
            depth,
            most,
            { onProgress(PageProgress(found = it)) }
        )

        val links = when (found) {
            is Outcome.Success -> found.value
            is Outcome.Failure -> return found
        }

        // The whole documentation is every page an index of the site lists, not its closest thirty.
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
            Outcome.Failure(problemOf(found.error))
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
            is Outcome.Failure -> return Outcome.Failure(problemOf(found.error))
        }

        var last: SectionStep? = null

        clipSection(
            url = url,
            links = links,
            // The model writes each page's notes for a section it can read in minutes, not for a documentation.
            withNotes = links.urls.size <= WITH_NOTES_PAGES
        ).collect { step ->
            last = step

            if (step is SectionStep.Clipping) {
                onProgress(
                    PageProgress(step.done, step.total, step.url)
                )
            }
        }

        return when (val step = last) {
            is SectionStep.Done -> {
                Outcome.Success(
                    WebClipSection
                        .notesOf(
                            done = step.copy(summary = describeSection(links)),
                            today = today(),
                            levels = depth
                        ).map { (path, text) -> NoteDraft(path, text) }
                )
            }

            is SectionStep.Failed -> {
                Outcome.Failure(problemOf(step.error))
            }

            else -> {
                Outcome.Failure(PageProblem.REFUSED)
            }
        }
    }

    private fun today(): String = CalendarDate
        .today(
            localCalendar,
            clock
        ).iso

    private fun problemOf(error: ClipError): PageProblem = when (error) {
        ClipError.BadAddress -> PageProblem.BAD_ADDRESS
        ClipError.LocalAddress -> PageProblem.LOCAL_ADDRESS
        ClipError.Offline -> PageProblem.OFFLINE
        ClipError.TooSlow -> PageProblem.TOO_SLOW
        ClipError.TooLarge -> PageProblem.TOO_LARGE
        is ClipError.Refused -> PageProblem.REFUSED
        ClipError.NotArticle -> PageProblem.NOT_ARTICLE
    }

    private companion object {
        const val WITH_NOTES_PAGES = 40
    }
}
