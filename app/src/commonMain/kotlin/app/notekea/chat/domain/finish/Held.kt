package app.notekea.chat.domain.finish

/** How much of what a task asks is in what a turn found: an answer of less than [ALL] says what the notes lack. */
enum class Held(val written: String) {
    ALL(written = "all"),
    PART(written = "part"),
    NOTHING(written = "nothing")
}
