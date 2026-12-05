package app.notekea.core.suggestions.domain

/** The kinds of suggestion the code finds in the person's notes, each turned on or off in Settings. */
enum class SuggestionKind {
    /** Open tasks left in last week's daily notes. */
    TASKS_LEFT,

    /** A date written in a note, coming within a month. */
    DATES_COMING,

    /** A `[[link]]` to a note that does not exist. */
    BROKEN_LINKS,

    /** Two notes almost the same, one named after the other ("Arepas", "Arepas (Copy 1)"). */
    DUPLICATES
}
