package app.notekea.chat.domain.prompt

/** What the instructions of several [OverviewKind]s say alike. */
internal object OverviewRules {
    const val PROPERTIES =
        "A property goes by its own name as the map gives it: a `date` is when it was, never a due date."

    const val TRUE = "Never claim more than the map says, nor a date it does not write."

    const val NOTHING_MOVES =
        "End by telling them, in your words, that nothing moves until they ask."
}
