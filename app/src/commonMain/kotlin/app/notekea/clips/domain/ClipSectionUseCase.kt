package app.notekea.clips.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last

/**
 * Clips a page and the pages it links under its own path ([SectionLinks]) one by one, reporting progress; a linked page
 * that fails is skipped and named, the main page must not fail. Notes are written only [withNotes], as hundreds of pages
 * take hours.
 */
class ClipSectionUseCase(private val clipWebPage: ClipWebPageUseCase) {
    operator fun invoke(
        url: String,
        links: SectionLinks,
        withNotes: Boolean = true
    ): Flow<SectionStep> = flow {
        val total = links.urls.size + 1
        val clips = mutableListOf<WebClip>()
        val skipped = mutableListOf<String>()

        (listOf(url) + links.urls).forEachIndexed { index, page ->
            emit(
                SectionStep.Clipping(index, total, page)
            )

            when (val step = clipWebPage(url = page, withNotes = withNotes).last()) {
                is ClipStep.Done -> {
                    clips += step.clip
                }

                is ClipStep.Failed -> {
                    if (index == 0) return@flow emit(SectionStep.Failed(step.error))
                    skipped += page
                }

                else -> {
                    skipped += page
                }
            }
        }

        val titled = WebClipSection.withoutSiteName(clips)

        emit(
            SectionStep.Done(
                titled.first(),
                titled.drop(1),
                skipped,
                links.about
            )
        )
    }
}
