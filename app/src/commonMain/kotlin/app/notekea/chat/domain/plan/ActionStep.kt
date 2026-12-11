package app.notekea.chat.domain.plan

import app.notekea.core.notes.domain.RelativePath

/**
 * A planned step checked against the vault (3.9): its [notes], found by their names, the fields as written ([line]
 * a line or a note as it is now, [text] as it will be), the [pages] read that a note is written from, and [content],
 * the text it will write, prepared before the card so the person confirms it.
 */
data class ActionStep(
    val kind: ActionKind,
    val notes: List<RelativePath> = emptyList(),
    val folder: RelativePath? = null,
    val target: RelativePath? = null,
    val template: RelativePath? = null,
    val title: String? = null,
    val text: String? = null,
    val line: String? = null,
    val property: String? = null,
    val value: String? = null,
    val tag: String? = null,
    val due: String? = null,
    val period: String? = null,
    val panel: String? = null,
    val theme: String? = null,
    val request: String? = null,
    val url: String? = null,
    val pages: List<ReadPage> = emptyList(),
    val content: List<NoteDraft> = emptyList(),
    // The figures a note written again no longer holds, shown on the card.
    val dropped: List<String> = emptyList()
)
