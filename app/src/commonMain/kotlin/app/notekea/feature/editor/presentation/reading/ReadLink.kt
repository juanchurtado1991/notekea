package app.notekea.feature.editor.presentation.reading

import app.notekea.core.notes.domain.links.LinkKind

sealed interface ReadLink {
    data class Note(val target: String, val kind: LinkKind) : ReadLink

    data class External(val uri: String) : ReadLink

    data class Tag(val name: String) : ReadLink

    data class File(val target: String) : ReadLink
}
