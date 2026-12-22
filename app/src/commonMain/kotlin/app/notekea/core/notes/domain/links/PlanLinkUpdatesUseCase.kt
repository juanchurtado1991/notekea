package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.RelativePath

/**
 * Prepares, without writing anything, the notes whose links must change after `from` was renamed or moved to [to],
 * from the vault's notes and attachments before it, so old links resolve as they did; a moved note's links included.
 * A rewritten link keeps its style (bare, a path, `.md`, relative, encoded) where it still resolves.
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
        to: RelativePath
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

        return notesBefore.mapNotNull { oldSource ->
            val source = oldSource.rebased(from, to)

            val text = noteContentStore.read(vaultPath, source)

            // A note moved to another folder is read whatever it names: its own relative links may break.
            val isMoved = source.parent != oldSource.parent

            val mayLink = text != null &&
                (isMoved || mayName(text, from.nameWithoutExtension))

            if (mayLink) {
                rewrite(text, oldSource, source, rename)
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

    /** Whether [text] holds [name] at all: a Markdown link may only hold it encoded (`My%20Note.md`). */
    private fun mayName(
        text: String,
        name: String
    ): Boolean = text.contains(name, true) ||
        percentDecoded(target = text).contains(name, true)

    private fun rewrite(
        text: String,
        oldSource: RelativePath,
        source: RelativePath,
        rename: Rename
    ): NoteRewrite? {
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

        val updated = edits
            .sortedByDescending { it.range.first }
            .fold(text) { current, edit ->
                current.replaceRange(edit.range, edit.replacement)
            }

        return NoteRewrite(
            source,
            text,
            updated,
            edits.size
        )
    }

    /**
     * How [link] changes, or null when it stays: a link to what was renamed always follows it; any other link only
     * when its note moved to another folder and the link, read from there, no longer leads where it did.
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

        val kept = if (hasExtension) path else LinkResolver.withoutMarkdownExtension(path)

        return if (link.kind == LinkKind.MARKDOWN_ENCODED) spacesEncoded(kept) else kept
    }

    private fun newWikiTarget(
        written: String,
        target: RelativePath,
        source: RelativePath,
        after: LinkResolver
    ): String {
        val trimmed = written.trim()
        val hasExtension = LinkResolver.withoutMarkdownExtension(target = trimmed) != trimmed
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
                LinkResolver.withoutMarkdownExtension(target.value)
            }
        }

        return if (hasExtension) text + RelativePath.MARKDOWN_EXTENSION else text
    }

    /** `./C` or `../B/C`: a wiki link written relative stays relative, from the note's new folder. */
    private fun relativeWikiTarget(folder: RelativePath, target: RelativePath): String {
        val path = LinkResolver.withoutMarkdownExtension(
            relativeTo(folder, target)
        )

        val isClimbing = path.startsWith(PARENT)

        return if (isClimbing) path else CURRENT + RelativePath.SEPARATOR + path
    }

    /** The rename being applied, with link resolution before and after it. */
    private class Rename(
        val from: RelativePath,
        val to: RelativePath,
        val before: LinkResolver,
        val after: LinkResolver,
        val hasAttachments: Boolean
    )

    /** The text that replaces [range] of a note. */
    private class Edit(
        val range: IntRange,
        val replacement: String
    )

    private companion object {
        const val CURRENT = "."
        const val PARENT = ".."
    }
}
