package app.notekea.core.web.domain

enum class PageProblem {
    BAD_ADDRESS,

    LOCAL_ADDRESS,
    OFFLINE,
    TOO_SLOW,

    TOO_LARGE,

    REFUSED,

    ASKS_LATER,

    NOT_ARTICLE,

    NO_BROWSER,

    NO_SANDBOX,

    BROWSER_FAILED;

    val isOfComputer: Boolean get() = this == NO_BROWSER || this == NO_SANDBOX
}
