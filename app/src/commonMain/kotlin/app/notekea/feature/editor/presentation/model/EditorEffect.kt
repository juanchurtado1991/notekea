package app.notekea.feature.editor.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.text.OutlineHeading

sealed interface EditorEffect {
    data object Closed : EditorEffect

    data class OpenLink(
        val source: RelativePath,
        val target: String,
        val kind: LinkKind,
        val inBackground: Boolean = false
    ) : EditorEffect

    data class OpenFile(val path: RelativePath) : EditorEffect

    data object FocusText : EditorEffect

    data class DayStep(val step: Int) : EditorEffect

    data class RevealHeading(val heading: OutlineHeading) : EditorEffect

    data object RequestNoteLink : EditorEffect

    data class RequestTag(val query: String) : EditorEffect

    data class ToggleBookmark(val path: RelativePath) : EditorEffect

    data class RevealFolder(val path: RelativePath) : EditorEffect

    data object RequestTemplate : EditorEffect

    data object OpenPropertySettings : EditorEffect

    data class SearchTag(val tag: String) : EditorEffect
}
