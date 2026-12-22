package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/**
 * A link of the note at [source] to a note nobody has. [target] names the note to make as a wiki link would, a Markdown
 * link's from the vault's root; [place] is where the link writes it in the note's body.
 */
data class BrokenLink(
    val source: RelativePath,
    val target: String,
    val place: IntRange
)
