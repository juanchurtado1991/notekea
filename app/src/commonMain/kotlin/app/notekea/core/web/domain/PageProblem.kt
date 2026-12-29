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

    /** The site was asked too much, by whoever shares this connection, and says to come back later. */
    ASKS_LATER,

    /** No article in it: a login wall, a home page, a file. */
    NOT_ARTICLE,

    /** No Chrome, Edge or Chromium here, nor the one Notekea downloads: pages are read with nothing else. */
    NO_BROWSER,

    /** This system does not let the browser keep pages apart from the computer, and it is never used without it. */
    NO_SANDBOX,

    /** The browser did not start, or ended before the page was read. */
    BROWSER_FAILED;

    /** Whether it is of the browser, so that no other page would be read either. */
    val isOfBrowser: Boolean get() = this == NO_BROWSER || this == NO_SANDBOX || this == BROWSER_FAILED
}
