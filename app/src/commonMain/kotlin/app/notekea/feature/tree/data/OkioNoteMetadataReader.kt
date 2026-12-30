package app.notekea.feature.tree.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.LineEnds
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.NoteTaskCollector
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks.Companion.BYTE_ORDER_MARK
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.text.TextTagFinder
import app.notekea.feature.tree.domain.watch.NoteMetadataReader
import kotlinx.coroutines.withContext
import okio.BufferedSource
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

/** Unclosed or oversized frontmatter counts as none, as in Obsidian. */
class OkioNoteMetadataReader(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : NoteMetadataReader {
    private val frontmatterReader = FrontmatterReader()
    private val textTagFinder = TextTagFinder()

    override suspend fun read(vaultPath: String, path: RelativePath): NoteMetadata? = withContext(dispatchers.io) {
        try {
            fileSystem
                .source(file = vaultPath.toPath() / path.value)
                .buffer()
                .use { source ->
                    val firstLine = lineOf(source)?.let { it.copy(text = it.text.removePrefix(BYTE_ORDER_MARK)) }

                    val readAhead = mutableListOf<TextLine>()

                    val yaml = firstLine?.takeIf { FrontmatterBlocks.isDelimiter(it.text) }?.let {
                        frontmatterOf(source, readAhead)
                    }

                    val start = if (yaml == null) sequenceOf(firstLine) + readAhead else emptySequence()

                    val text = start + linesOf(source)

                    val tasks = NoteTaskCollector()

                    val textTags = textTagFinder.tags(
                        text.filterNotNull().onEach { tasks.read(it.text, it.end) }.map { it.text }
                    )

                    val header = yaml?.let { FrontmatterBlocks.headerOf(it) }

                    val metadata = header?.let {
                        frontmatterReader.metadataOf(it)
                    } ?: NoteMetadata.NONE

                    val properties = header?.let { propertiesOf(it) }.orEmpty()

                    metadata.copy(textTags = textTags, properties = properties, tasks = tasks.tasks)
                }
        } catch (_: IOException) {
            null
        }
    }

    private fun propertiesOf(header: String): List<NoteProperty> {
        return (
            frontmatterReader.read(header = header) as? FrontmatterContent.Properties
        )?.properties.orEmpty()
    }

    private fun frontmatterOf(source: BufferedSource, lines: MutableList<TextLine>): String? {
        var length = 0

        while (length <= MAX_FRONTMATTER_CHARACTERS) {
            val line = lineOf(source) ?: return null

            // Same delimiter rule as NoteDocument, or task offsets would be counted from a different body and could not
            // be toggled.
            if (FrontmatterBlocks.isDelimiter(line.text)) {
                return lines.joinToString(StringPatterns.NEW_LINE) { it.text }
            }

            lines += line
            length += line.text.length
        }

        return null
    }

    /** Capped so a huge one-line file is never read whole into memory; the rest of the line is skipped. */
    private fun lineOf(source: BufferedSource): TextLine? {
        val end = source.indexOf(NEW_LINE, 0, MAX_LINE_BYTES)
        if (end != -1L) return endedLineOf(source.readUtf8(end + 1))

        val isLast = !source.request(MAX_LINE_BYTES)
        if (isLast) return source.readUtf8().ifEmpty { null }?.let { TextLine(it, StringPatterns.EMPTY) }

        val start = source.readUtf8(MAX_LINE_BYTES)
        var isAfterReturn = start.endsWith(LineEnds.RETURN)

        while (true) {
            val next = source.indexOf(NEW_LINE, 0, MAX_LINE_BYTES)

            if (next != -1L) {
                if (next > 0) isAfterReturn = source.buffer[next - 1] == RETURN
                source.skip(next + 1)
                val end = if (isAfterReturn) StringPatterns.WINDOWS_NEW_LINE else StringPatterns.NEW_LINE
                return TextLine(start, end)
            }

            if (!source.request(MAX_LINE_BYTES)) {
                source.skip(source.buffer.size)
                return TextLine(start, StringPatterns.EMPTY)
            }

            isAfterReturn = source.buffer[MAX_LINE_BYTES - 1] == RETURN
            source.skip(MAX_LINE_BYTES)
        }
    }

    private fun endedLineOf(written: String): TextLine {
        val text = written.removeSuffix(StringPatterns.NEW_LINE).removeSuffix(LineEnds.RETURN)
        return TextLine(text, written.substring(text.length))
    }

    private fun linesOf(source: BufferedSource): Sequence<TextLine> {
        var read = 0

        return generateSequence {
            source.takeIf { read < MAX_TEXT_CHARACTERS }?.let { lineOf(it) }
        }.onEach { read += it.text.length + 1 }
    }

    private data class TextLine(val text: String, val end: String)

    companion object {
        const val MAX_FRONTMATTER_CHARACTERS = 64 * 1024
        const val MAX_TEXT_CHARACTERS = 1024 * 1024
        private const val MAX_LINE_BYTES = 1024L * 1024
        private const val NEW_LINE = '\n'.code.toByte()
        private const val RETURN = '\r'.code.toByte()
    }
}
