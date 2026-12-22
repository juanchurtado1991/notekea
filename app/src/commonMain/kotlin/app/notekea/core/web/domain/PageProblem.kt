package app.notekea.core.web.domain

/** Why a web page could not be read or clipped; no note is left behind. */
enum class PageProblem {
    /** Not an http or https address. */
    BAD_ADDRESS,

    /** An address on this computer or its local network, never fetched. */
    LOCAL_ADDRESS,
    OFFLINE,
    TOO_SLOW,

    /** Larger than a web article should be. */
    TOO_LARGE,

    /** The site refused it: an error page, a login or a paywall. */
    REFUSED,

    /** No article in it: a page that needs JavaScript, a login wall, a home page, a file. */
    NOT_ARTICLE
}
