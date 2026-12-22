package app.notekea.chat.domain.writing

import app.notekea.core.domain.Outcome

/** Reads the article of a web page the task wrote, for agent mode; the shell gives it the clips feature. */
fun interface PageReader {
    suspend fun read(url: String): Outcome<String, PageProblem>
}
