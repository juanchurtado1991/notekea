package app.notekea.feature.clips.domain.update

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.feature.clips.domain.article.ArticleChange
import app.notekea.feature.clips.domain.article.PageAddress
import app.notekea.feature.clips.domain.clip.WebClip
import app.notekea.feature.clips.domain.clip.WebClipNote
import app.notekea.feature.clips.domain.section.ListedPage
import app.notekea.feature.clips.domain.section.SourceSection
import app.notekea.feature.clips.domain.section.WebClipSection
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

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

        val fresh = newPages(clips.values.filterNotNull(), onPage)

        val titled = WebClipSection.withoutSiteName(clips.values.filterNotNull() + fresh).takeLast(fresh.size)
        var result = UpdateStep.Done()

        clips.forEach { (note, clip) ->
            result += rewritten(note, clip?.article?.text)
        }

        return result.copy(added = added(titled))
    }

    suspend fun add(urls: List<String>, onPage: suspend (url: String) -> Unit): List<RelativePath> {
        val clips = urls.mapNotNull { url ->
            onPage(url)
            notes.clipOf(url)
        }

        return added(clips)
    }

    // A half-loaded page counts as unread, so it never replaces a whole copy.
    private suspend fun wholeOf(url: String): WebClip? = notes.clipOf(url)?.takeIf { it.isWhole }

    // The note is read again here so edits made while the update ran are kept; null page means unreadable.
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

    private suspend fun remarked(path: RelativePath, latest: String, article: String): UpdateStep.Done {
        rewrite(path, latest, WebSourceNote.reread(latest, article))
        return UpdateStep.Done(unchanged = 1)
    }

    // Written and reported together even when cancelled, or an open editor would mistake it for an external change.
    private suspend fun rewrite(
        path: RelativePath,
        latest: String,
        text: String
    ): Boolean = withContext(NonCancellable) {
        val isWritten = notes.replace(vaultPath, path, latest, text)
        if (isWritten) onRewritten(path)
        isWritten
    }

    // A redirecting link to an already-clipped page is not new; its address is only known once read.
    private suspend fun newPages(read: List<WebClip>, onPage: suspend (String) -> Unit): List<WebClip> {
        val index = section.index ?: return emptyList()

        val isSection = section.notes.size > 1 || WebSourceNote.hasPages(index.text)
        if (!isSection) return emptyList()

        val known = (section.notes.map { it.source } + read.map { it.url })
            .map { PageAddress.keyOf(it) }
            .toMutableSet()

        val linked = notes
            .pagesOf(url = index.source, levels = WebSourceNote.levelsOf(index.text))
            .filter {
                PageAddress.keyOf(address = it) !in known
            }.distinctBy { PageAddress.keyOf(it) }

        return linked.mapNotNull { url ->
            onPage(url)
            val clip = wholeOf(url) ?: return@mapNotNull null

            val isNew = known.add(PageAddress.keyOf(clip.url))
            known += PageAddress.keyOf(url)
            clip.takeIf { isNew }
        }
    }

    private suspend fun added(clips: List<WebClip>): List<RelativePath> {
        val index = section.index ?: return emptyList()
        if (clips.isEmpty()) return emptyList()
        val listed = WebSourceNote.pagesOf(index.text)
        val taken = (section.names + listed.map { nameKeyOf(it.name) }).toMutableSet()

        // A listed page whose note is gone was deleted by the person: never clip it back.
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
