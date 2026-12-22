package app.notekea.suggestions.domain

/** How far along a tip is, the basics first: a tip of a later level waits for the earlier ones. */
enum class TipLevel {
    START,
    ORGANIZE,
    CHAT,
    WEB,
    STUDY,
    MORE
}
