package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * Plans, without writing, the link changes after `from` moved to [to], resolving against the vault before the move; a
 * moved note's own links included. A rewritten link keeps its style where it still resolves. Each note is read and
 * rewritten at its `placeNow`, when it was moved again since; those `settled`, by their path before the move, are left.
 */
class PlanLinkUpdatesUseCase(
    private val noteContentStore: NoteContentStore,
    private val linkFinder: LinkFinder
) {
    suspend operator fun invoke(
        vaultPath: String,
        notesBefore: Set<RelativePath>,
        attachmentsBefore: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath,
        settled: Set<RelativePath> = emptySet(),
        placeNow: (RelativePath) -> RelativePath = { it }
    ): List<NoteRewrite> {
        // Every attachment of the vault is known, not only the renamed one: a folder of pictures follows its rename,
        // and a bare `![[pic.png]]` that two pictures share leads to neither, so it is never rewritten to one.
        val rename = Rename(
            from,
            to,
            LinkResolver(notesBefore, attachmentsBefore),
            LinkResolver(
                rebased(notesBefore, from, to),
                rebased(attachmentsBefore, from, to)
            ),
            attachmentsBefore.isNotEmpty()
        )

        return (notesBefore - settled).mapNotNull { oldSource ->
            val source = oldSource.rebased(from, to)

            val place = placeNow(source)
            val text = noteContentStore.read(vaultPath, place)

            // A note moved to another folder is read whatever it names: its own relative links may break.
            val isMoved = source.parent != oldSource.parent

            val mayLink = text != null &&
                (isMoved || mayName(text, from.nameWithoutExtension))

            if (mayLink) {
                rewrite(text, oldSource, source, rename)?.let { NoteRewrite(place, text, it) }
            } else {
                null
            }
        }
    }

    private fun rebased(
        paths: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath
    ): List<RelativePath> = paths.map { it.rebased(from, to) }

    /** A Markdown link may only hold [name] encoded (`My%20Note.md`). */
    private fun mayName(
        text: String,
        name: String
    ): Boolean {
        val key = nameKeyOf(name)
        return key in nameKeyOf(text) || key in nameKeyOf(percentDecoded(text))
    }

    private fun rewrite(
        text: String,
        oldSource: RelativePath,
        source: RelativePath,
        rename: Rename
    ): String? {
        // In a vault with no attachments, a link to anything but a note leads nowhere, so only note links are read.
        val links = if (rename.hasAttachments) {
            linkFinder.findWithAttachments(text)
        } else {
            linkFinder.find(text)
        }

        val edits = links.mapNotNull { link ->
            editOf(
                text,
                link,
                oldSource,
                source,
                rename
            )
        }

        if (edits.isEmpty()) return null

        return edits
            .sortedByDescending { it.range.first }
            .fold(text) { current, edit ->
                current.replaceRange(edit.range, edit.replacement)
            }
    }

    /**
     * Null when [link] stays: a link to what was renamed follows it; another only when its note moved and the link no
     * longer leads where it did.
     */
    private fun editOf(
        text: String,
        link: NoteLink,
        oldSource: RelativePath,
        source: RelativePath,
        rename: Rename
    ): Edit? {
        val resolved = rename.before.resolve(link, oldSource) ?: return null

        if (!resolved.target.isWithin(rename.from)) {
            if (source.parent == oldSource.parent) return null

            val stillLeads = rename
                .after
                .resolve(link = link, source = source)
                ?.target == resolved.target

            if (stillLeads) return null
        }

        val target = resolved.target.rebased(rename.from, rename.to)

        val written = newLinkTarget(
            link,
            resolved,
            target,
            source,
            rename.after
        )

        // A wiki link cannot name a note whose name holds `#`, `^`, `|` or brackets: it becomes a Markdown link.
        val isUnwritableWiki = link.kind == LinkKind.WIKI && !isWikiLinkable(written)

        // In angle brackets a `#` starts the heading and a `>` ends the target, so such a name is written encoded
        // without them: `<C# basics.md>` would lead to "C".
        val isUnwritableAngle = link.kind == LinkKind.MARKDOWN_ANGLE && !isAngleLinkable(written)

        return when {
            written == link.target -> {
                null
            }

            isUnwritableAngle -> {
                Edit(
                    angleSpan(text, link),
                    angleAsEncoded(text, link, written)
                )
            }

            isUnwritableWiki -> {
                Edit(
                    linkSpan(text, link),
                    wikiAsMarkdown(
                        text,
                        link,
                        target,
                        source
                    )
                )
            }

            else -> {
                Edit(
                    link.targetStart until link.targetEnd,
                    written
                )
            }
        }
    }

    private fun newLinkTarget(
        link: NoteLink,
        resolved: ResolvedLink,
        target: RelativePath,
        source: RelativePath,
        after: LinkResolver
    ): String = when (link.kind) {
        LinkKind.WIKI -> {
            newWikiTarget(link.target, target, source, after)
        }

        LinkKind.MARKDOWN_ANGLE, LinkKind.MARKDOWN_ENCODED -> {
            newMarkdownTarget(link, resolved, target, source)
        }
    }

    private fun newMarkdownTarget(
        link: NoteLink,
        resolved: ResolvedLink,
        target: RelativePath,
        source: RelativePath
    ): String {
        val folder = source.folder
        val isFromRoot = link.target.startsWith(RelativePath.SEPARATOR)

        val path = when {
            resolved.isRelativeToSource -> relativeTo(folder, target)
            isFromRoot -> RelativePath.SEPARATOR + target.value
            else -> target.value
        }

        // `[text](Note)` stays without `.md`, as it was written.
        val hasExtension = link.target.endsWith(
            RelativePath.MARKDOWN_EXTENSION,
            true
        )

        val kept = if (hasExtension) path else RelativePath.withoutMarkdownExtension(path)

        return if (link.kind == LinkKind.MARKDOWN_ENCODED) spacesEncoded(kept) else kept
    }

    private fun newWikiTarget(
        written: String,
        target: RelativePath,
        source: RelativePath,
        after: LinkResolver
    ): String {
        val trimmed = written.trim()
        val hasExtension = RelativePath.withoutMarkdownExtension(trimmed) != trimmed
        val first = trimmed.substringBefore(RelativePath.SEPARATOR)
        val isRelative = first == CURRENT || first == PARENT

        val isBare = RelativePath.SEPARATOR !in trimmed &&
            after.isUniqueName(target.nameWithoutExtension)

        val text = when {
            isBare -> {
                target.nameWithoutExtension
            }

            isRelative -> {
                relativeWikiTarget(source.folder, target)
            }

            else -> {
                RelativePath.withoutMarkdownExtension(target.value)
            }
        }

        return if (hasExtension) text + RelativePath.MARKDOWN_EXTENSION else text
    }

    /** `./C` or `../B/C`: a relative wiki link stays relative, from the note's new folder. */
    private fun relativeWikiTarget(folder: RelativePath, target: RelativePath): String {
        val path = RelativePath.withoutMarkdownExtension(
            relativeTo(folder, target)
        )

        val isClimbing = path.startsWith(PARENT)

        return if (isClimbing) path else CURRENT + RelativePath.SEPARATOR + path
    }

    private class Rename(
        val from: RelativePath,
        val to: RelativePath,
        val before: LinkResolver,
        val after: LinkResolver,
        val hasAttachments: Boolean
    )

    private class Edit(
        val range: IntRange,
        val replacement: String
    )

    private companion object {
        const val CURRENT = "."
        const val PARENT = ".."
    }
}
