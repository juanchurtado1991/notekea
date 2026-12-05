package app.notekea.suggestions.domain

/** What a tip's Try it opens: the chat with a request written, or the feature itself. */
enum class TipTry {
    CHAT,
    NOTE_LINK,
    QUICK_SWITCHER,
    TASKS,
    TEMPLATES,
    BOOKMARK,
    TAGS,
    WEB_CLIP,
    STUDY,
    CARD,
    CHARTS,
    SYNC
}
