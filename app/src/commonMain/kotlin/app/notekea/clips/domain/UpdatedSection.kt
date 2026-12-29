package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * One section of web sources updated: its pages read again, compared with the notes as they are when each is written,
 * and new pages its index links clipped without the model.
 */
internal class UpdatedSection(
    private val section: SourceSection,
    private val notes: WebSourceNotes,
    private val vaultPath: String,
    private val today: String,
    private val onRewritten: (path: RelativePath) -> Unit = {}
) {
    suspend fun run(onPage: suspend (url: String) -> Unit): UpdateStep.Done {
        val clips = section.notes.associateWith { note ->
            onPage(note.source)
            wholeOf(note.source)
        }

        val fresh = newPages(
            clips.values.filterNotNull(),
            onPage
        )

        val titled = WebClipSection.withoutSiteName(clips.values.filterNotNull() + fresh).takeLast(fresh.size)
        var result = UpdateStep.Done()

        clips.forEach { (note, clip) ->
            result += rewritten(note, clip?.article?.text)
        }

        return result.copy(added = added(titled))
    }

    /** The pages at [urls] clipped into the section as new notes, each told to [onPage] first; their paths. */
    suspend fun add(urls: List<String>, onPage: suspend (url: String) -> Unit): List<RelativePath> {
        val clips = urls.mapNotNull { url ->
            onPage(url)
            notes.clipOf(url)
        }

        return added(clips)
    }

    // A page read before it had loaded is as one not read: it would take the place of a copy that is whole.
    private suspend fun wholeOf(url: String): WebClip? = notes.clipOf(url)?.takeIf { it.isWhole }

    // What came of the note with [article], null when its page could not be read. The note is read again here, minutes
    // after the update began: what the person wrote meanwhile is what is kept.
    private suspend fun rewritten(note: SourceNote, article: String?): UpdateStep.Done {
        val failed = UpdateStep.Done(failed = 1)
        val latest = article?.let { notes.read(vaultPath, note.path) } ?: return failed

        val change = WebSourceNote.changeOf(latest, article)

        val isSafe = when (change) {
            ArticleChange.NONE -> return UpdateStep.Done(unchanged = 1)
            ArticleChange.REREAD -> return remarked(note.path, latest, article)
            ArticleChange.EDITED -> return UpdateStep.Done(edited = listOf(note.path))
            ArticleChange.GONE -> false
            ArticleChange.UNKNOWN -> notes.keepCopy(vaultPath, note.path, latest)
            ArticleChange.NEW -> true
        }

        val isWritten = isSafe && rewrite(note.path, latest, WebSourceNote.updated(latest, article, today))
        if (!isWritten) return failed
        val copied = listOf(note.path).takeIf { change == ArticleChange.UNKNOWN }
        return UpdateStep.Done(listOf(note.path), copied = copied.orEmpty())
    }

    // The page is not known to have changed: the note keeps its article, and only says how the page reads now. A mark
    // that cannot be written is tried again at the next update: nothing of the page is lost.
    private suspend fun remarked(path: RelativePath, latest: String, article: String): UpdateStep.Done {
        rewrite(path, latest, WebSourceNote.reread(latest, article))
        return UpdateStep.Done(unchanged = 1)
    }

    // Written and told as one, even when the update is stopped meanwhile: an editor that has the note open with unsaved
    // edits would take it for another app's change.
    private suspend fun rewrite(
        path: RelativePath,
        latest: String,
        text: String
    ): Boolean = withContext(NonCancellable) {
        val isWritten = notes.replace(vaultPath, path, latest, text)
        if (isWritten) onRewritten(path)
        isWritten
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

        val linked = notes
            .pagesOf(
                url = index.source,
                levels = WebSourceNote.levelsOf(index.text)
            ).filter {
                PageAddress.keyOf(address = it) !in known
            }.distinctBy { PageAddress.keyOf(it) }

        return linked.mapNotNull { url ->
            onPage(url)
            val clip = wholeOf(url) ?: return@mapNotNull null

            // Where the link ended, once followed: a page a note already has, or one two links led to.
            val isNew = known.add(PageAddress.keyOf(clip.url))
            known += PageAddress.keyOf(url)
            clip.takeIf { isNew }
        }
    }

    // Each new page as a note under a name no note of the folder has, the person's own included, then in the index.
    private suspend fun added(clips: List<WebClip>): List<RelativePath> {
        val index = section.index ?: return emptyList()
        if (clips.isEmpty()) return emptyList()
        val listed = WebSourceNote.pagesOf(index.text)
        val taken = (section.names + listed.map { nameKeyOf(it.name) }).toMutableSet()

        // A page the index lists whose note is gone was deleted by the person: it is not clipped back at every update.
        // An index written before says no address, and its page is known by its name, made as a new page's is.
        val deleted = listed.filter { nameKeyOf(it.name) !in section.names }
        val names = deleted.filter { it.address == null }.map { nameKeyOf(WebClipNote.nameOf(it.name)) }

        val written = clips.mapNotNull { clip ->
            val wanted = WebClipNote.nameOf(clip.title)
            val isDeleted = deleted.any { it.isAt(clip.url) } || nameKeyOf(wanted) in names
            if (isDeleted) return@mapNotNull null
            val name = WebClipSection.uniqueName(wanted, taken)
            val path = section.folder.child("$name${RelativePath.MARKDOWN_EXTENSION}")

            val isWritten = notes.create(
                vaultPath,
                path,
                WebClipNote.textOf(clip, today)
            )

            (path to ListedPage(section.folder.name, name, clip.url)).takeIf { isWritten }
        }

        val latest = notes.read(vaultPath, index.path)

        if (latest != null && written.isNotEmpty()) {
            rewrite(index.path, latest, WebSourceNote.withPages(latest, written.map { it.second }))
        }

        return written.map { it.first }
    }
}
