package app.notekea.chat.domain.plan

import app.notekea.core.notes.domain.RelativePath

/**
 * A planned step checked against the vault (3.9): the [notes] it acts on, found by their names (up to 50), the fields
 * as written (a changed line: [line] as the note writes it, [text] as it will be), the [pages] read that a note is
 * written from, and [content], the text it will write, prepared before the card so the person confirms it.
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
    val content: List<NoteDraft> = emptyList()
)
