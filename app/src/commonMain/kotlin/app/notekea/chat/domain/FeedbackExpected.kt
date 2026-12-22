package app.notekea.chat.domain

/** What a person expected of a turn they marked bad: the choices under the thumbs down. */
enum class FeedbackExpected {
    NO_CHANGE,
    WRONG_NOTE,
    NOT_UNDERSTOOD,
    OTHER
}
