package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * A source site's page not clipped yet that may answer a question: [about] comes from the site's index or the words of
 * its address; [section] is the notes it would join.
 */
data class FoundSourcePage(
    val url: String,
    val about: String,
    val section: RelativePath
)
