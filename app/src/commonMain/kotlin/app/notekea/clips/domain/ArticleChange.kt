package app.notekea.clips.domain

/** What a page read again means for the article its note keeps. */
enum class ArticleChange {
    /** The page says what it said, or the note keeps no article of it. */
    NONE,

    /** The page lost its article: a wall, or a "not found" that answers as a page. */
    GONE,

    /** The note was marked by an earlier way of reading pages, and nothing tells that its page changed since. */
    REREAD,

    /** The page changed, and so did its article in the note: that text is the person's now. */
    EDITED,

    /** The page changed, and the note does not say whether its article is as it was clipped. */
    UNKNOWN,

    /** The page changed, and its article in the note is as it was clipped. */
    NEW
}
