package app.notekea.core.web.domain

/** Why a web search gave nothing. */
enum class WebSearchProblem {
    OFFLINE,
    BLOCKED,
    NOTHING_FOUND
}
