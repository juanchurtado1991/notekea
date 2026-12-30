package app.notekea.clips.domain

import app.notekea.core.web.domain.PageProblem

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
