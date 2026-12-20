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
            notePaths = look.notes.map { it.file.path },
            attachmentPaths = look.attachments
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
                }
                .mapNotNull { link ->
                    val target = nameOf(target = link.target) ?: return@mapNotNull null
                    if (isDay(target = target, look = look)) return@mapNotNull null
                    val line = body.lineNumberAt(index = link.targetStart)

                    Suggestion.BrokenLink(
                        path = path,
                        line = line,
                        target = target,
                        place = link.targetStart until link.targetEnd
                    )
                }
                .distinctBy { it.id }
        }
    }

    // The note a link names, without its heading; null when it names none, or a file of another kind. [target] is
    // the wiki link's target group (MarkdownPatterns.WIKI_LINK, through LinkFinder), which never holds its alias.
    private fun nameOf(target: String): String? {
        val name = MarkdownPatterns.noteOfTarget(target = target).trim()

        val last = name.substringAfterLast(delimiter = RelativePath.SEPARATOR)

        val isNote = last.endsWith(suffix = RelativePath.MARKDOWN_EXTENSION, ignoreCase = true)
        val isOtherFile = EXTENSION in last && !isNote

        return name.takeIf {
            it.isNotEmpty() && !isOtherFile
        }
    }

    private fun isDay(target: String, look: VaultLook): Boolean {
        val name = target.substringAfterLast(delimiter = RelativePath.SEPARATOR)
        val path = dailyNotes.pathOf(date = look.today, settings = look.daily)

        val asDaily = path.parent?.child(name = name + RelativePath.MARKDOWN_EXTENSION)
            ?: RelativePath(value = name + RelativePath.MARKDOWN_EXTENSION)

        return dailyNotes.dateOf(path = asDaily, settings = look.daily) != null
    }

    private companion object {
        const val EXTENSION = "."
    }
}
