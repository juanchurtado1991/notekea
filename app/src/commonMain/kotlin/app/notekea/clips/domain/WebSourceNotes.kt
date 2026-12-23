package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTrash
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.createFilled
import app.notekea.core.notes.domain.createUnderFreeName
import app.notekea.core.notes.domain.nameKeyOf
import kotlinx.coroutines.flow.last

/** The vault's web source notes, by section, and the pages they came from: what an update and a search work on. */
class WebSourceNotes(
    private val clipWebPage: ClipWebPageUseCase,
    private val findSection: FindSectionUseCase,
    private val noteScanner: NoteScanner,
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations
) {
    /** The article of the page at [url] as a clip, without notes; null when it cannot be read. */
    internal suspend fun clipOf(url: String): WebClip? =
        (clipWebPage(url = url, withNotes = false).last() as? ClipStep.Done)?.clip

    /** The pages the section of the page at [url] has now, [levels] deep; none when it cannot be read. */
    internal suspend fun pagesOf(
        url: String,
        levels: Int
    ): List<String> = findSection(url, levels, isClipped = true).valueOrNull()?.urls.orEmpty()

    internal suspend fun read(
        vaultPath: String,
        path: RelativePath
    ): String? = noteContentStore.read(vaultPath, path)

    /** [text] in place of [latest], as the note was read; false when it changed meanwhile. */
    internal suspend fun replace(
        vaultPath: String,
        path: RelativePath,
        latest: String,
        text: String
    ): Boolean = noteContentStore.replace(vaultPath, path, latest, text) is Outcome.Success

    /** A copy of the note at [path], its [text], in the vault's trash; false when it cannot be written. */
    internal suspend fun keepCopy(vaultPath: String, path: RelativePath, text: String): Boolean {
        noteFileOperations.createFolder(vaultPath, VaultTrash.PATH)

        return createUnderFreeName(
            noteFileOperations,
            vaultPath,
            VaultTrash.PATH,
            path.nameWithoutExtension,
            RelativePath.MARKDOWN_EXTENSION
        ) { copy ->
            createFilled(noteFileOperations, noteContentStore, vaultPath, copy, text)
        } is Outcome.Success
    }

    /** A new note at [path]; false, and nothing written, when something is there already. */
    internal suspend fun create(vaultPath: String, path: RelativePath, text: String): Boolean {
        path.parent?.let { noteFileOperations.createFolder(vaultPath, it) }
        return createFilled(noteFileOperations, noteContentStore, vaultPath, path, text) is Outcome.Success
    }

    // The clipped notes [target] names, by section: a page clipped alone is a section of one, and a note inside a
    // section's folder stands for its whole section, whose pages are cleaned of the site's menus together.
    internal suspend fun sectionsOf(vaultPath: String, target: RelativePath): List<SourceSection> {
        if (!WebSourcesFolder.holds(target)) return emptyList()

        val files = noteScanner
            .scan(vaultPath)
            .valueOrNull()
            ?.files
            .orEmpty()
        val notes = files.map { it.path }.filter { WebSourcesFolder.holds(it) }

        val isAll = WebSourcesFolder.isItself(target)

        return notes
            .groupBy { keyOf(it) }
            .filter { (key, _) ->
                isAll || key == keyOf(target)
            }.map { (key, paths) ->
                val read = paths.mapNotNull { path ->
                    val text = read(vaultPath, path) ?: return@mapNotNull null
                    val source = WebSourceNote.sourceOf(text) ?: return@mapNotNull null
                    SourceNote(path, text, source)
                }

                SourceSection(
                    folderOf(key, paths),
                    read,
                    read.firstOrNull {
                        it.path.parent?.let(WebSourcesFolder::isItself) == true
                    },
                    paths.map { nameKeyOf(it.nameWithoutExtension) }.toSet()
                )
            }.filter { it.notes.isNotEmpty() }
    }

    // The folder the section's pages are in, as it is written on disk; the one a clip would make when it has none.
    private fun folderOf(key: String, paths: List<RelativePath>): RelativePath = paths
        .flatMap { it.ancestors }
        .firstOrNull { it.parent?.let(WebSourcesFolder::isItself) == true }
        ?: paths.first().folder.child(key)

    // "web sources/Docs.md" and "web sources/docs/Page.md" are both of the section "docs": the folder is lowercase.
    private fun keyOf(path: RelativePath): String {
        val inside = nameKeyOf(path.insideNamed(WebSourcesFolder.PATH).orEmpty())
        val first = inside.substringBefore(RelativePath.SEPARATOR)

        val isInFolder = RelativePath.SEPARATOR in inside

        val note = first.removeSuffix(RelativePath.MARKDOWN_EXTENSION)

        return if (isInFolder) first else note
    }
}
