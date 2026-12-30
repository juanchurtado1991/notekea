package app.notekea.feature.clips.domain.section

import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.domain.clip.WebClip

sealed interface SectionStep {
    data class Clipping(
        val done: Int,
        val total: Int,
        val url: String
    ) : SectionStep

    data class Done(
        val main: WebClip,
        val pages: List<WebClip>,
        val skipped: List<String>,
        val about: Map<String, String> = emptyMap(),
        val summary: String? = null
    ) : SectionStep

    data class Failed(val error: PageProblem) : SectionStep
}
