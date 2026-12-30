package app.notekea.feature.editor.presentation.reading

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.MarkdownBlocks
import app.notekea.core.notes.domain.text.OutlineHeading
import app.notekea.feature.editor.presentation.attachments.AttachmentView

sealed interface ReadingSegment {
    data class Markdown(val text: String, val start: Int) : ReadingSegment

    data class Attachment(val view: AttachmentView) : ReadingSegment

    data class Query(val text: String, val source: String) : ReadingSegment

    companion object {
        fun of(
            text: String,
            attachments: List<AttachmentView>,
            headings: List<OutlineHeading> = emptyList(),
            offset: Int = 0
        ): List<ReadingSegment> {
            val segments = mutableListOf<ReadingSegment>()
            var start = 0

            val addMarkdown = { end: Int ->
                text
                    .substring(startIndex = start, endIndex = end)
                    .takeIf { it.isNotBlank() }
                    ?.let { segments += Markdown(it, start) }
            }

            cutsOf(
                text = text,
                attachments = attachments,
                headings = headings,
                offset = offset
            ).forEach { cut ->
                if (cut.lineStart < start) return@forEach
                addMarkdown(cut.lineStart)
                start = cut.lineStart

                val piece = cut.view?.let { Attachment(it) } ?: cut.query

                if (piece != null) {
                    segments += piece
                    start = minOf(cut.lineEnd + 1, text.length)
                }
            }

            addMarkdown(text.length)

            return segments
        }

        private fun cutsOf(
            text: String,
            attachments: List<AttachmentView>,
            headings: List<OutlineHeading>,
            offset: Int
        ): List<Cut> {
            val files = attachments
                .filter {
                    it.embed.isOwnLine &&
                        it.embed.range.first >= offset &&
                        it.embed.range.last < offset + text.length
                }.map { view ->
                    val lineStart = text.lineStartAt(view.embed.range.first - offset)
                    val lineEnd = text.lineEndAt(view.embed.range.last - offset)
                    Cut(lineStart, lineEnd, view)
                }

            val titles = headings
                .filter { it.offset < text.length }
                .map { heading -> Cut(heading.offset, heading.offset) }

            return (files + titles + queriesOf(text)).sortedBy { it.lineStart }
        }

        private fun queriesOf(text: String): List<Cut> {
            if (!MarkdownBlocks.mayHoldQuery(text)) return emptyList()
            val tracker = FenceTracker()
            val cuts = mutableListOf<Cut>()
            var opened: Int? = null
            var lineStart = 0

            while (lineStart < text.length) {
                val lineEnd = text.lineEndAt(lineStart)

                val wasOpen = tracker.isOpen

                tracker.read(text, lineStart, lineEnd)

                val line = text.substring(lineStart, lineEnd).trim()

                val isQueryOpening =
                    !wasOpen &&
                        tracker.isOpen &&
                        MarkdownBlocks.isQueryOpening(line)

                if (isQueryOpening) {
                    opened = lineStart
                }

                if (wasOpen && !tracker.isOpen) {
                    opened?.let {
                        cuts += queryCut(
                            text,
                            it,
                            lineStart,
                            lineEnd
                        )
                    }

                    opened = null
                }

                lineStart = lineEnd + 1
            }

            return cuts
        }

        private fun queryCut(text: String, start: Int, lastLine: Int, end: Int): Cut {
            val firstLineEnd = text.indexOf(StringPatterns.NEW_LINE_CHAR, start)

            val yaml = text.substring(firstLineEnd + 1, lastLine)

            val source = text.substring(start, end)

            return Cut(
                start,
                end,
                query = Query(yaml, source)
            )
        }

        private data class Cut(
            val lineStart: Int,
            val lineEnd: Int,
            val view: AttachmentView? = null,
            val query: Query? = null
        )
    }
}
