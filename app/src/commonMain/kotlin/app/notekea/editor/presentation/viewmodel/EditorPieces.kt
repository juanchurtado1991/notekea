package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.StringPatterns.SPACE
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.isTableRow
import app.notekea.core.notes.domain.links.isWikiLinkable
import app.notekea.core.notes.domain.links.markdownLink
import app.notekea.editor.domain.CardLines
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.LineCompletion
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.PieceText
import app.notekea.editor.domain.TableText
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PieceDraft
import app.notekea.editor.presentation.toolbar.FormatActions

/**
 * The pieces of a note changed by a button or a menu instead of in its text: a code block, a query, a link and a
 * video in their dialog, an image's width, and a card taken out of the note. Each change is one edit, undone
 * in one step, and is dropped when the text it was read from is no longer there.
 */
internal class EditorPieces(
    private val host: EditorHost,
    private val textEdits: EditorTextEdits,
    private val onVideoAdd: (PieceContent.Title) -> Unit,
    private val onVideoChange: (PieceContent.Title) -> Unit
) {
    /** Whether the note being looked for is to be shown inside this one, not linked. */
    private var isEmbedding = false

    fun on(intent: EditorIntent.Piece) {
        if (intent == EditorIntent.OnPieceClose) return close(isCancelled = true)
        if (!host.state.value.isEditable) return close(isCancelled = true)

        when (intent) {
            is EditorIntent.OnPieceAdd -> add(content = intent.content)
            is EditorIntent.OnPieceEdit -> edit(range = intent.range)
            is EditorIntent.OnPieceSave -> save(content = intent.content)
            is EditorIntent.OnLinkNotePick -> pickNote(link = intent.link)
            EditorIntent.OnLinkRemove -> removeLink()
            is EditorIntent.OnEmbedResize -> resize(range = intent.range, width = intent.width)
            is EditorIntent.OnCardRemove -> remove(range = intent.range)
            EditorIntent.OnNoteEmbedRequest -> embedNote()
            EditorIntent.OnLineComplete -> completeLine()
            EditorIntent.OnPieceClose -> Unit
        }
    }

    /** New code, and a new link, take the selected words as their text: a card has none to type over in the note. */
    private fun add(content: PieceContent) {
        val filled = when (content) {
            is PieceContent.Code -> content.copy(text = selected())
            is PieceContent.Link -> content.copy(text = selected().replace(NEW_LINE, SPACE).trim())
            else -> content
        }

        open(draft = PieceDraft(content = filled))
    }

    /** The line at the cursor, whole: its code in the dialog, a table with the cursor in its second row, its video. */
    private fun completeLine() {
        val text = host.buffer.text
        val end = host.buffer.selection.end
        val start = text.lineStartAt(index = end)
        val line = text.substring(startIndex = start, endIndex = end)

        when (LineCompletion.of(text = text, cursor = end)) {
            LineCompletion.CODE -> {
                edit(range = start until end)
            }

            LineCompletion.TABLE -> {
                val table = LineCompletion.tableOf(header = line) ?: return
                writeLine(start = start, end = end, block = table)
            }

            LineCompletion.VIDEO -> {
                val video = PieceContent.Title(
                    title = "",
                    address = line.trim()
                )

                writeLine(
                    start = start,
                    end = end,
                    block = PieceText.write(content = video)
                )

                onVideoChange(video)
            }

            null -> {}
        }
    }

    /** Puts [block] in place of the line from [start] to [end], apart from the text around it; the cursor, after it. */
    private fun writeLine(start: Int, end: Int, block: String) {
        val text = host.buffer.text
        val isUnderText = start > 0 && text.lineStartAt(index = start - 1) < start - 1
        val isLast = end == text.length
        val isOverText = end + 1 < text.length && text[end + 1] != NEW_LINE_CHAR
        val before = if (isUnderText) NEW_LINE else ""
        val after = if (isLast || isOverText) NEW_LINE else ""
        val table = TableText.of(text = block)
        val inBlock = table?.cell(row = 1, column = 0)?.start ?: (block.length + 1)

        host.buffer.edit {
            replace(
                start = start,
                end = end,
                text = before + block + after
            )

            selection = TextRange(index = start + before.length + inBlock)
        }
    }

    /** The quick switcher looks for a note, which [takeNote] then shows inside this one. */
    private fun embedNote() {
        if (!host.state.value.isEditable) return
        isEmbedding = true
        textEdits.requestPicker(effect = EditorEffect.RequestNoteLink)
    }

    private fun open(draft: PieceDraft) {
        if (!host.state.value.isEditable) return
        textEdits.keepSelectionForPicker()
        host.reduce { it.copy(pieceDraft = draft) }
    }

    /** The selected words; none of a selected card, whose Markdown is not text to put in another. */
    private fun selected(): String {
        val selection = host.buffer.selection
        val words = host.buffer.text.substring(startIndex = selection.min, endIndex = selection.max)
        val isDeck = host.state.value.isDeck
        return if (NoteCard.of(words, start = 0, isDeck = isDeck) == null) words else ""
    }

    private fun edit(range: IntRange) {
        val written = textAt(range = range) ?: return
        val content = PieceText.read(written = written) ?: return
        val isEmptyQuery = content is PieceContent.Query && content.text.isBlank()

        val shown = if (isEmptyQuery) {
            PieceContent.Query(text = FormatActions.QUERY_TEXT)
        } else {
            content
        }

        open(draft = PieceDraft(content = shown, range = range, written = written))
    }

    private fun save(content: PieceContent) {
        val draft = host.state.value.pieceDraft ?: return
        val range = draft.range

        if (range == null) {
            host.reduce { it.copy(pieceDraft = null) }
            val video = videoOf(content = content)
            if (video != null) return onVideoAdd(video)
            val markdown = PieceText.write(content = content)
            val isLink = content is PieceContent.Link

            val action = if (isLink) {
                FormatAction.WebLink(markdown = markdown)
            } else {
                FormatAction.Embed(markdown = markdown)
            }

            return textEdits.format(action = action)
        }

        // Saved as it was: the note keeps how it was written (`https://…`, or `<https://…>`), but for a fence alone.
        val isAsItWas = content == PieceText.read(written = draft.written)
        val isCode = content is PieceContent.Code || content is PieceContent.Query
        val isOpenFence = isCode && NoteCard.of(text = draft.written, start = 0) == null
        if (isAsItWas && !isOpenFence) return close(isCancelled = false)

        val isInTable = isTableRow(
            text = host.buffer.text.toString(),
            offset = range.first
        )

        replace(
            range = range,
            written = draft.written,
            replacement = PieceText.write(content = content, isInTable = isInTable)
        )

        close(isCancelled = false)
        if (content is PieceContent.Title) onVideoChange(content)
    }

    /** The video a new link to YouTube is, as a pasted one; in a table's row it stays a link. */
    private fun videoOf(content: PieceContent): PieceContent.Title? {
        val link = content as? PieceContent.Link ?: return null

        val isInTable = isTableRow(
            text = host.buffer.text.toString(),
            offset = host.buffer.selection.min
        )

        val isVideo = !isInTable && YouTubeLinks.idOf(url = link.address) != null
        // A link without a text of its own shows its address, which is no title.
        val title = link.text.takeIf { it != link.address }.orEmpty()
        return PieceContent.Title(title = title, address = link.address).takeIf { isVideo }
    }

    private fun pickNote(link: PieceContent.Link) {
        val draft = host.state.value.pieceDraft ?: return
        host.reduce { it.copy(pieceDraft = draft.copy(content = link, isPickingNote = true)) }
        host.emit(effect = EditorEffect.RequestNoteLink)
    }

    /** Whether [action] is the note looked for to show here, or from the dialog, which is then back with it. */
    fun takeNote(action: FormatAction): Boolean {
        val isEmbed = isEmbedding
        isEmbedding = false
        if (isEmbed) return embed(note = action)
        val draft = host.state.value.pieceDraft?.takeIf { it.isPickingNote } ?: return false
        val link = draft.content as? PieceContent.Link ?: return false
        val note = action as? FormatAction.NoteLink ?: return false

        val changed = draft.copy(
            content = linkTo(note = note, from = link),
            isPickingNote = false
        )

        host.reduce { it.copy(pieceDraft = changed) }
        return true
    }

    /** A name that cannot be between `[[` and `]]` is left to be a link. */
    private fun embed(note: FormatAction): Boolean {
        val target = (note as? FormatAction.NoteLink)?.target?.takeIf {
            isWikiLinkable(target = it)
        }
            ?: return false

        val markdown = EMBED_OPEN + target + MarkdownSyntax.WIKI_LINK_CLOSE
        textEdits.format(action = FormatAction.Embed(markdown = markdown))
        return true
    }

    /** Whether the search of a link's note ended with none chosen: the dialog is back as it was. */
    fun resumeDialog(): Boolean {
        isEmbedding = false
        val draft = host.state.value.pieceDraft?.takeIf { it.isPickingNote } ?: return false
        host.reduce { it.copy(pieceDraft = draft.copy(isPickingNote = false)) }
        return true
    }

    /** [from] leading to [note], its text kept unless it was only the name of the note before. */
    private fun linkTo(note: FormatAction.NoteLink, from: PieceContent.Link): PieceContent {
        val isOnlyName = from.text.isBlank() || from.text == from.address
        val text = if (isOnlyName) note.path.nameWithoutExtension else from.text
        val wikiLink = PieceContent.Link(text = text, address = note.target, isNote = true)
        val source = note.source?.takeUnless { isWikiLinkable(target = note.target) }

        // `[[C# notes]]` would lead to a heading of "C": the toolbar writes such a name as a Markdown link too.
        val markdown = source?.let { markdownLink(label = text, target = note.path, source = it) }
        return markdown?.let { PieceText.read(written = it) } ?: wikiLink
    }

    private fun removeLink() {
        val draft = host.state.value.pieceDraft ?: return
        val link = draft.content as? PieceContent.Link ?: return
        draft.range?.let { replace(range = it, written = draft.written, replacement = link.text) }
        close(isCancelled = false)
    }

    private fun resize(range: IntRange, width: Int?) {
        val written = textAt(range = range) ?: return
        val resized = PieceText.withWidth(written = written, width = width)
        replace(range = range, written = written, replacement = resized)
    }

    private fun remove(range: IntRange) {
        if (textAt(range = range) == null) return
        val line = CardLines.lineOf(text = host.buffer.text, range = range)

        host.buffer.edit {
            replace(
                start = line.first,
                end = line.last + 1,
                text = ""
            )

            selection = TextRange(index = line.first.coerceAtMost(length))
        }

        host.emit(effect = EditorEffect.FocusText)
    }

    /** Writes [replacement] at [range] unless the text there is no longer what was [written]. */
    private fun replace(range: IntRange, written: String, replacement: String) {
        val isChanged = textAt(range = range) == written && written != replacement
        if (!isChanged) return

        host.buffer.edit {
            replace(
                start = range.first,
                end = range.last + 1,
                text = replacement
            )
        }
    }

    private fun textAt(range: IntRange): String? {
        val text = host.buffer.text

        val isInside =
            range.first >= 0 &&
                range.last < text.length &&
                !range.isEmpty()

        if (!isInside) return null

        return text.substring(
            startIndex = range.first,
            endIndex = range.last + 1
        )
    }

    /** The dialog closes and the text takes the keyboard back, with the selection it had when nothing changed. */
    private fun close(isCancelled: Boolean) {
        if (host.state.value.pieceDraft == null) return
        host.reduce { it.copy(pieceDraft = null) }
        textEdits.releasePickerSelection(isCancelled = isCancelled)
        host.emit(effect = EditorEffect.FocusText)
    }

    private companion object {
        const val EMBED_OPEN = "![["
    }
}
