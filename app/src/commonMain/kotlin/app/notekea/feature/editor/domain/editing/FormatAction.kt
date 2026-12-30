package app.notekea.feature.editor.domain.editing

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.editor.domain.blocks.LineStyle
import app.notekea.feature.editor.domain.embeds.Embed

sealed interface FormatAction {
    sealed interface Block : FormatAction

    sealed interface Inline : FormatAction

    data class Wrap(val mark: String, val placeholder: String) : Inline

    data class Line(val style: LineStyle, val placeholder: String) : FormatAction

    data class Callout(
        val type: String,
        val title: String,
        val placeholder: String,
        val isFolded: Boolean
    ) : Block

    data class Table(
        val columnNames: List<String>,
        val rows: Int,
        val cellText: String
    ) : Block

    data object Divider : Block

    data class Embed(val markdown: String) : Block

    /** Falls back to a Markdown link when the name holds what ends a wiki link early (`C# notes`). */
    data class NoteLink(
        val target: String,
        val path: RelativePath,
        val source: RelativePath?
    ) : Inline

    data class WebLink(val markdown: String) : Inline

    data class Tag(val name: String) : Inline
}

val FormatAction.replacesSelection: Boolean
    get() = this is FormatAction.Embed || this is FormatAction.WebLink || this is FormatAction.Tag
