package app.notekea.core.platform.domain

/** Why an address was not opened. */
enum class LinkProblem {
    /** It leads to a file or a program of this computer or its network, which a note's text may not start. */
    LOCAL,

    /** It is no address, or the system has nothing to open it with. */
    FAILED
}
