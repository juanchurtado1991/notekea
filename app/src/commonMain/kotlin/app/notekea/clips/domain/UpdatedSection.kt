package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * One section of web sources updated ([UpdateWebSourcesUseCase]): its pages read again, cleaned together of what the
 * site repeats on each, compared with the notes as they are when each is written, and the pages its index now links
 * that no note came from clipped as new, without the model.
 */
internal class UpdatedSection(
    private val section: SourceSection,
    private val tools: UpdateWebSourcesUseCase,
    private val vaultPath: String,
    private val today: String
) {
    // Each rewritten note's text before, without which an editor that has the note open with unsaved edits puts the
    // old page back on its next save.
    private val originals = mutableMapOf<RelativePath, String>()

    suspend fun run(onPage: suspend (url: String) -> Unit): UpdateStep.Done {
        val clips = section.notes.associateWith { note ->
            onPage(note.source)
            tools.clipOf(note.source)
        }

        val fresh = newPages(
            clips.values.filterNotNull(),
            onPage
        )

        val read = clips.values.filterNotNull() + fresh

        // The code review of 2026-12-11: a section cleaned of the site's menus when clipped, with too few of its
        // pages read now to clean them again, would rewrite each note with the menus. It waits for the next update.
        val isUncleanable = WebClipSection.isCleanable(section.notes.size) &&
            !WebClipSection.isCleanable(read.size)

        val cleaned = cleaned(read)
        var result = UpdateStep.Done()

        clips.forEach { (note, clip) ->
            val article = clip
                ?.takeUnless { isUncleanable }
                ?.let {
                    cleaned[it.url] ?: it
                }?.article
                ?.text

            result = when (rewritten(note, article)) {
                true -> result.copy(result.updated + note.path)
                false -> result.copy(unchanged = result.unchanged + 1)
                null -> result.copy(failed = result.failed + 1)
            }
        }

        return result.copy(
            originals = originals.toMap(),
            added = added(
                fresh
                    .takeUnless { isUncleanable }
                    .orEmpty()
                    .map {
                        cleaned[it.url] ?: it
                    }
            )
        )
    }

    /** The pages at [urls] clipped into the section as new notes, each told to [onPage] first; their paths. */
    suspend fun add(urls: List<String>, onPage: suspend (url: String) -> Unit): List<RelativePath> {
        val clips = urls.mapNotNull { url ->
            onPage(url)
            tools.clipOf(url)
        }

        return added(clips)
    }

    // Whether the note was rewritten with [article]; null when its page could not be read, or reads as gone. The
    // note is read again here, minutes after the update began: what the person wrote meanwhile is what is kept.
    private suspend fun rewritten(note: SourceNote, article: String?): Boolean? {
        article ?: return null

        val latest = tools.read(vaultPath, note.path) ?: return null

        val isGone = WebSourceNote.looksGone(latest, article)

        if (isGone) return null

        val isSame = WebSourceNote.isSame(latest, article)

        if (isSame) return false

        val isWritten = tools.write(
            vaultPath,
            note.path,
            WebSourceNote.updated(latest, article, today)
        )

        if (!isWritten) return null
        originals[note.path] = latest

        return true
    }

    // The pages the index links now that no note of the section came from. A link that only redirects to a page a
    // note has (/docs/latest/x to /docs/v3/x) is not new: its address is known once it is read.
    private suspend fun newPages(
        read: List<WebClip>,
        onPage: suspend (String) -> Unit
    ): List<WebClip> {
        val index = section.index ?: return emptyList()

        // A page clipped alone stays alone: only a section, clipped with its pages, gets the new ones.
        val isSection = section.notes.size > 1 || WebSourceNote.hasPages(index.text)
        if (!isSection) return emptyList()

        val known = (section.notes.map { it.source } + read.map { it.url })
            .map { PageAddress.keyOf(it) }
            .toMutableSet()

        val linked = tools
            .pagesOf(
                url = index.source,
                levels = WebSourceNote.levelsOf(index.text)
            ).filter {
                PageAddress.keyOf(address = it) !in known
            }.distinctBy { PageAddress.keyOf(it) }

        return linked.mapNotNull { url ->
            onPage(url)
            val clip = tools.clipOf(url) ?: return@mapNotNull null

            // Where the link ended, once followed: a page a note already has, or one two links led to.
            val isNew = known.add(PageAddress.keyOf(clip.url))
            known += PageAddress.keyOf(url)
            clip.takeIf { isNew }
        }
    }

    // The clips by their address, without the site's menus and name, when they are a section and not a page alone.
    private fun cleaned(clips: List<WebClip>): Map<String, WebClip> {
        val main = clips.firstOrNull() ?: return emptyMap()

        val done = WebClipSection.cleaned(
            SectionStep.Done(
                main,
                clips.drop(1),
                emptyList()
            )
        )

        return (listOf(done.main) + done.pages).associateBy { it.url }
    }

    // Each new page as a note under a name no note of the folder has, the person's own included, then in the index.
    private suspend fun added(clips: List<WebClip>): List<RelativePath> {
        val index = section.index ?: return emptyList()
        if (clips.isEmpty()) return emptyList()
        val taken = section.names.toMutableSet()

        // A page the index lists whose note is gone was deleted by the person: it is not clipped back at every
        // update.
        val deleted = WebSourceNote
            .pagesOf(text = index.text)
            .map { it.lowercase() }
            .filter {
                it !in section.names
            }.toSet()

        val written = clips.mapNotNull { clip ->
            val wanted = WebClipNote.nameOf(clip.title)
            if (wanted.lowercase() in deleted) return@mapNotNull null
            val name = WebClipSection.uniqueName(wanted, taken)
            val path = section.folder.child("$name${RelativePath.MARKDOWN_EXTENSION}")

            val isWritten = tools.create(
                vaultPath,
                path,
                WebClipNote.textOf(clip, today)
            )

            (path to name).takeIf { isWritten }
        }

        val links = written.map { (_, name) -> "${section.folder.name}/$name|$name" }

        val latest = tools.read(
            vaultPath,
            index.path
        ) ?: return written.map { it.first }

        tools.write(
            vaultPath,
            index.path,
            WebSourceNote.withPages(latest, links)
        )

        return written.map { it.first }
    }
}
