package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.Templates
import app.notekea.core.notes.domain.text.NoteText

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
                    .distinctBy { nameKeyOf(it.target) }
            }
    }

    private fun brokenOf(link: NoteLink, source: RelativePath, resolver: LinkResolver): BrokenLink? {
        val target = targetOf(link, source) ?: return null
        val note = resolver.closest(link, source) ?: resolver.closestWiki(target, source)
        if (note != null) return null
        return BrokenLink(source, target, link.targetStart until link.targetEnd)
    }

    private fun targetOf(link: NoteLink, source: RelativePath): String? {
        val written = when (link.kind) {
            LinkKind.WIKI -> link.target.trim().takeUnless(EmbedTarget::isFile)
            LinkKind.MARKDOWN_ANGLE -> fromRoot(link.target, source)
            LinkKind.MARKDOWN_ENCODED -> fromRoot(percentDecoded(link.target), source)
        }

        return written?.let { RelativePath.withoutMarkdownExtension(it) }?.ifEmpty { null }
    }

    private fun fromRoot(target: String, source: RelativePath): String {
        val folder = if (target.startsWith(RelativePath.SEPARATOR)) RelativePath.ROOT else source.folder
        return resolvedFrom(folder, target)?.value ?: target
    }
}
