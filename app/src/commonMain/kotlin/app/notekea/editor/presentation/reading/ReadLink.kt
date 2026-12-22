package app.notekea.editor.presentation.reading

import app.notekea.core.notes.domain.links.LinkKind

/**
 * A link clicked in a note: to a vault note, a `#tag`, a file embedded in a paragraph, or anything else (a web page, an
 * email address).
 */
sealed interface ReadLink {
    /** [target] is the link's target only (no alias or heading); [kind] says how to resolve it. */
    data class Note(
        val target: String,
        val kind: LinkKind
    ) : ReadLink

    data class External(val uri: String) : ReadLink

    /** [name] is the tag without `#` (`recipe/venezuelan`). */
    data class Tag(val name: String) : ReadLink

    /** A file embedded inside a paragraph (`![[menu.pdf]]`), [target] as the note writes it. */
    data class File(val target: String) : ReadLink
}
