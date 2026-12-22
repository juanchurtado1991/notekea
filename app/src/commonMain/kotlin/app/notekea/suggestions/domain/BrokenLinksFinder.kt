package app.notekea.suggestions.domain

import app.notekea.core.domain.lineNumberAt
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.templates.DailyNotes

/**
 * `[[links]]` to notes that do not exist, one suggestion a note and target. A link to a heading of the same note
 * (`[[#Ideas]]`), to a file that is not a note (`![[photo.png]]`) or to a day's daily note, made when that day
 * comes, is left out.
 */
internal class BrokenLinksFinder(private val linkFinder: LinkFinder) {
    private val dailyNotes = DailyNotes()

    fun of(look: VaultLook): List<Suggestion.BrokenLink> {
        val resolver = LinkResolver(
            look.notes.map { it.file.path },
            look.attachments
        )

        return look.written.flatMap { note ->
            val path = note.file.path
            val body = look.texts[path]?.body.orEmpty()

            linkFinder
                .find(markdown = body)
                .filter { it.kind == LinkKind.WIKI }
                // A name two notes share is no broken link: the closest of them is what a click opens.
                .filter {
                    resolver.closest(link = it, source = path) == null
                }.mapNotNull { link ->
                    val target = nameOf(link.target) ?: return@mapNotNull null
                    if (isDay(target, look)) return@mapNotNull null
                    val line = body.lineNumberAt(link.targetStart)

                    Suggestion.BrokenLink(
                        path,
                        line,
                        target,
                        link.targetStart until link.targetEnd
                    )
                }.distinctBy { it.id }
        }
    }

    // The note a link names, without its heading; null when it names none, or a file of another kind. [target] is
    // the wiki link's target group (MarkdownPatterns.WIKI_LINK, through LinkFinder), which never holds its alias.
    private fun nameOf(target: String): String? {
        val name = MarkdownPatterns.noteOfTarget(target).trim()

        val last = name.substringAfterLast(RelativePath.SEPARATOR)

        val isNote = last.endsWith(RelativePath.MARKDOWN_EXTENSION, true)
        val isOtherFile = EXTENSION in last && !isNote

        return name.takeIf {
            it.isNotEmpty() && !isOtherFile
        }
    }

    private fun isDay(target: String, look: VaultLook): Boolean {
        val name = target.substringAfterLast(RelativePath.SEPARATOR)
        val path = dailyNotes.pathOf(look.today, look.daily)

        val asDaily = path.parent?.child(name + RelativePath.MARKDOWN_EXTENSION)
            ?: RelativePath(name + RelativePath.MARKDOWN_EXTENSION)

        return dailyNotes.dateOf(path = asDaily, settings = look.daily) != null
    }

    private companion object {
        const val EXTENSION = "."
    }
}
