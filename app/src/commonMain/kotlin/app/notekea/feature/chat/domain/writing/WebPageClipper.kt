package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.web.domain.PageProblem

interface WebPageClipper {
    suspend fun clip(url: String): Outcome<NoteDraft, PageProblem>

    suspend fun sectionOf(url: String, language: String? = null): Outcome<SectionAsked, PageProblem>

    suspend fun counted(
        url: String,
        depth: Int,
        onProgress: suspend (PageProgress) -> Unit = {}
    ): Outcome<SectionAsked, PageProblem>

    suspend fun clipSection(
        url: String,
        isEvery: Boolean = false,
        depth: Int = 1,
        onProgress: suspend (PageProgress) -> Unit = {}
    ): Outcome<List<NoteDraft>, PageProblem>
}
