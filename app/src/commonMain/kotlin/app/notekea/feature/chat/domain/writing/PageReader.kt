package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.web.domain.PageProblem

fun interface PageReader {
    suspend fun read(url: String): Outcome<String, PageProblem>
}
