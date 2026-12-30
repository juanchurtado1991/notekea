package app.notekea.core.platform.domain

enum class LinkProblem {
    LOCAL,

    /** It is no address, or the system has nothing to open it with. */
    FAILED
}
