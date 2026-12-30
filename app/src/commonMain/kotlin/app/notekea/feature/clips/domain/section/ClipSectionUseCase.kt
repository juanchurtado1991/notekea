package app.notekea.feature.clips.domain.section

import app.notekea.feature.clips.domain.clip.ClipStep
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.clip.WebClip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last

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
            emit(SectionStep.Clipping(index, total, page))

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
