package app.notekea.chat.domain.sources

/**
 * A source site's page not clipped yet that may hold what the notes lack; [section] is the vault path of the note it
 * would join.
 */
data class SourcePage(
    val url: String,
    val about: String,
    val section: String
)
