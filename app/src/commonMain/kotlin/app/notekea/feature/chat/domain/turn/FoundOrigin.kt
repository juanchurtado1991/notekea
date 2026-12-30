package app.notekea.feature.chat.domain.turn

internal enum class FoundOrigin(val isResult: Boolean) {
    RESULT(true),

    HELD(false),

    WORKED(true),

    SHARED(false),

    MADE_AGAIN(false),

    UNREAD(false),

    SHOWN_AGAIN(true),

    KEPT_ASIDE(true),

    DROPPED(false),

    NO_CHANGE(true)
}
