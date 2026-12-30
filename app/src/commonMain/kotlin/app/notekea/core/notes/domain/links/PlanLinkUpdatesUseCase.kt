package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.attachments.AttachmentFolder
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.settings.VaultSettingsReader

class PlanLinkUpdatesUseCase(
    private val noteContentStore: NoteContentStore,
    private val linkFinder: LinkFinder,
    private val vaultSettingsReader: VaultSettingsReader? = null
) {
    suspend operator fun invoke(
        vaultPath: String,
        notesBefore: Set<RelativePath>,
        attachmentsBefore: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath,
        settled: Set<RelativePath> = emptySet(),
        placeNow: (RelativePath) -> RelativePath = { it }
    ): LinkUpdatePlan {
        val attachmentFolder = AttachmentFolder(vaultSettingsReader?.attachmentFolderPath(vaultPath))

        val rename = Rename(
            from,
            to,
            LinkResolver(notesBefore, attachmentsBefore, attachmentFolder),
            LinkResolver(
                rebased(notesBefore, from, to),
                rebased(attachmentsBefore, from, to),
                attachmentFolder
            ),
            attachmentsBefore.isNotEmpty()
        )

        val shared = (notesBefore + attachmentsBefore).filter {
            it.isWithin(from) && !rename.before.isUniqueName(it.nameWithoutExtension)
        }

        val names = (listOf(from, to) + shared).map { it.nameWithoutExtension }.distinct()
        val unread = mutableListOf<RelativePath>()

        val rewrites = (notesBefore - settled).mapNotNull { oldSource ->
            val source = oldSource.rebased(from, to)

            val place = placeNow(source)
            val read = noteContentStore.readText(vaultPath, place)
            if (read.errorOrNull() is NotesError.Unreadable) unread += place
            val text = read.valueOrNull()

            val isMoved = source.parent != oldSource.parent

            val mayLink = text != null &&
                (isMoved || mayName(text, names))

            if (mayLink) {
                rewrite(text, oldSource, source, rename)?.let { NoteRewrite(place, text, it) }
            } else {
                null
            }
        }

        return LinkUpdatePlan(rewrites, unread)
    }

    private fun rebased(
        paths: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath
    ): List<RelativePath> = paths.map { it.rebased(from, to) }

    private fun rewrite(
        text: String,
        oldSource: RelativePath,
        source: RelativePath,
        rename: Rename
    ): String? {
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

    private fun editOf(
        text: String,
        link: NoteLink,
        oldSource: RelativePath,
        source: RelativePath,
        rename: Rename
    ): Edit? {
        val certain = rename.before.resolve(link, oldSource)
        val opened = certain?.target ?: rename.before.closest(link, oldSource) ?: return null

        val target = opened.rebased(rename.from, rename.to)

        val stays = when {
            certain != null && opened.isWithin(rename.from) -> false
            certain == null && target.name != opened.name -> true
            else -> rename.after.closest(link, source) == target
        }

        if (stays) return null
        val resolved = certain ?: ResolvedLink(opened, false)

        val written = newLinkTarget(
            link,
            resolved,
            target,
            source,
            rename.after
        )

        val isUnwritableWiki = link.kind == LinkKind.WIKI && !isWikiLinkable(written)

        // `#` and `>` end an angle-bracket target, so such names are written encoded without brackets.
        val isUnwritableAngle = link.kind == LinkKind.MARKDOWN_ANGLE && !isAngleLinkable(written)

        return when {
            written == link.target -> {
                null
            }

            isUnwritableAngle -> {
                Edit(angleSpan(text, link), angleAsEncoded(text, link, written))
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
                Edit(link.targetStart until link.targetEnd, written)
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
            newMarkdownTarget(link, resolved, target, source, after)
        }
    }

    private fun newMarkdownTarget(
        link: NoteLink,
        resolved: ResolvedLink,
        target: RelativePath,
        source: RelativePath,
        after: LinkResolver
    ): String {
        val folder = source.folder
        val isFromRoot = link.target.startsWith(RelativePath.SEPARATOR)

        val isRelative = resolved.isRelativeToSource || after.hasFile(folder, target.value)

        val path = when {
            isFromRoot -> RelativePath.SEPARATOR + target.value
            isRelative -> relativeTo(folder, target)
            else -> target.value
        }

        val hasExtension = link.target.endsWith(RelativePath.MARKDOWN_EXTENSION, true)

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

        val isBare = RelativePath.SEPARATOR !in trimmed &&
            after.isUniqueName(target.nameWithoutExtension)

        val text = when {
            isBare -> {
                target.nameWithoutExtension
            }

            isRelativeWiki(trimmed) -> {
                relativeWiki(source.folder, target)
            }

            else -> {
                after.wikiPathTo(target, source)
            }
        }

        return if (hasExtension) text + RelativePath.MARKDOWN_EXTENSION else text
    }

    private class Rename(
        val from: RelativePath,
        val to: RelativePath,
        val before: LinkResolver,
        val after: LinkResolver,
        val hasAttachments: Boolean
    )

    private class Edit(val range: IntRange, val replacement: String)
}
