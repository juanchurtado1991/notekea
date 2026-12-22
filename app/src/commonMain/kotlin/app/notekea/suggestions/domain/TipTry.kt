package app.notekea.suggestions.domain

/**
 * What a tip's Try it opens: the chat with a request written, or the feature itself; never the step that teaches it,
 * which the person takes there, so a tip is learnt by use and not by its button.
 */
enum class TipTry {
    CHAT,
    QUICK_SWITCHER,
    TASKS,
    TEMPLATES,
    TAGS,
    WEB_CLIP,
    STUDY,
    CHARTS,
    SYNC
}
