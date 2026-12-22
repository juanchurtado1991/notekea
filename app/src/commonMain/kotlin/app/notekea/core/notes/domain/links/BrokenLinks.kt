package app.notekea.core.notes.domain.links

import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.Templates

/**
 * The links that name a note and lead to nothing, wiki links and Markdown ones, one per note and target. A name several
 * notes share leads to the closest one; a link to a heading of its own note, a file of another kind (an image, a PDF)
 * or a day's note is not broken, nor are a template's.
 */
class BrokenLinks(private val linkFinder: LinkFinder) {
    private val dailyNotes = DailyNotes()
    private val templates = Templates()

    fun of(
        notes: Collection<NoteEntry>,
        attachments: Collection<RelativePath>,
        texts: Map<RelativePath, NoteText>,
        today: CalendarDate,
        daily: DailyNoteSettings,
        templatesFolder: String?
    ): List<BrokenLink> {
        val paths = notes.map { it.file.path }
        val resolver = LinkResolver(paths, attachments)
        val dailyFolder = dailyNotes.pathOf(today, daily).folder

        fun isDay(target: String): Boolean {
            val name = target.substringAfterLast(RelativePath.SEPARATOR)
            val note = dailyFolder.child(name + RelativePath.MARKDOWN_EXTENSION)
            return dailyNotes.dateOf(note, daily) != null
        }

        return paths
            .filterNot { templates.isTemplate(it, templatesFolder) }
            .flatMap { source ->
                linkFinder
                    .find(texts[source]?.body.orEmpty())
                    .mapNotNull { brokenOf(it, source, resolver) }
                    .filterNot { isDay(it.target) }
                    .distinctBy { it.target.lowercase() }
            }
    }

    private fun brokenOf(link: NoteLink, source: RelativePath, resolver: LinkResolver): BrokenLink? {
        val target = targetOf(link, source) ?: return null
        val note = resolver.closest(link, source) ?: resolver.closestWiki(target, source)
        if (note != null) return null
        return BrokenLink(source, target, link.targetStart until link.targetEnd)
    }

    // A Markdown link is read from its note's folder and a wiki link from the vault's root: the same name for both.
    private fun targetOf(link: NoteLink, source: RelativePath): String? {
        val written = when (link.kind) {
            LinkKind.WIKI -> link.target.trim().takeUnless(::isOtherFile)
            LinkKind.MARKDOWN_ANGLE -> fromRoot(link.target, source)
            LinkKind.MARKDOWN_ENCODED -> fromRoot(percentDecoded(link.target), source)
        }

        return written?.let { RelativePath.withoutMarkdownExtension(it) }?.ifEmpty { null }
    }

    private fun fromRoot(target: String, source: RelativePath): String {
        val folder = if (target.startsWith(RelativePath.SEPARATOR)) RelativePath.ROOT else source.folder
        return resolvedFrom(folder, target)?.value ?: target
    }

    // By an extension the app knows: "Release 1.2" and "Dr. Ruiz" are notes.
    private fun isOtherFile(target: String): Boolean =
        AttachmentKind.of(target) != AttachmentKind.OTHER || DocumentFormat.of(RelativePath(target)) != null
}
