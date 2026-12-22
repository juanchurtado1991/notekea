package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.RelativePath

/** [related] closest first, [linked] in link order; [isTooLong] when the model could read none of the note. */
data class RelatedNotes(
    val related: List<RelatedNote>,
    val linked: List<RelativePath>,
    val isTooLong: Boolean = false
)
