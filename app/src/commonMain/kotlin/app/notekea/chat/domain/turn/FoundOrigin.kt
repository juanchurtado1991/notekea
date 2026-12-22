package app.notekea.chat.domain.turn

/**
 * Where an entry of what a turn found came from, and so whether it [isResult]: something looked up, which backs a
 * figure, and not a line of the loop's own.
 */
internal enum class FoundOrigin(val isResult: Boolean) {
    /** A tool's result, recall's included. */
    RESULT(true),

    /** What the model is told in place of a call held, or of a show that failed. */
    HELD(false),

    /** The sums of the columns of a table read, worked out by the app for a row added under it. */
    WORKED(true),

    /** A name several notes share, told the first time it is called. */
    SHARED(false),

    /** A call made again, a shared name called again, or a change refused again as it was. */
    MADE_AGAIN(false),

    /** A call that could not be read. */
    UNREAD(false),

    /** A result kept aside and made again, shown whole once more. */
    SHOWN_AGAIN(true),

    /** In a fit only: the parts of the dropped results the budget kept. */
    KEPT_ASIDE(true),

    /** In a fit only: the line said in place of the dropped results. */
    DROPPED(false),

    /** Told to the answer of a turn that tried to change the notes and changed nothing. */
    NO_CHANGE(true)
}
