package app.notekea.feature.clips.domain.update

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.files.VaultTrash
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.notes.domain.files.createUnderFreeName
import app.notekea.core.notes.domain.text.createFilled
import app.notekea.feature.clips.domain.clip.ClipStep
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.clip.WebClip
import app.notekea.feature.clips.domain.section.FindSectionUseCase
import app.notekea.feature.clips.domain.section.SourceSection
import kotlinx.coroutines.flow.last

class WebSourceNotes(
    private val clipWebPage: ClipWebPageUseCase,
    private val findSection: FindSectionUseCase,
    private val noteScanner: NoteScanner,
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations
) {
    internal suspend fun clipOf(url: String): WebClip? =
        (clipWebPage(url = url, withNotes = false).last() as? ClipStep.Done)?.clip

    internal suspend fun pagesOf(
        url: String,
        levels: Int
    ): List<String> = findSection(url, levels, isClipped = true).valueOrNull()?.urls.orEmpty()

    internal suspend fun read(vaultPath: String, path: RelativePath): String? = noteContentStore.read(vaultPath, path)

    internal suspend fun replace(
        vaultPath: String,
        path: RelativePath,
        latest: String,
        text: String
    ): Boolean = noteContentStore.replace(vaultPath, path, latest, text) is Outcome.Success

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

    internal suspend fun create(vaultPath: String, path: RelativePath, text: String): Boolean {
        path.parent?.let { noteFileOperations.createFolder(vaultPath, it) }
        return createFilled(noteFileOperations, noteContentStore, vaultPath, path, text) is Outcome.Success
    }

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

    private fun folderOf(key: String, paths: List<RelativePath>): RelativePath = paths
        .flatMap { it.ancestors }
        .firstOrNull { it.parent?.let(WebSourcesFolder::isItself) == true }
        ?: paths.first().folder.child(key)

    // "web sources/Docs.md" and "web sources/docs/Page.md" share the section "docs": its folder is lowercase.
    private fun keyOf(path: RelativePath): String {
        val inside = nameKeyOf(path.insideNamed(WebSourcesFolder.PATH).orEmpty())
        val first = inside.substringBefore(RelativePath.SEPARATOR)

        val isInFolder = RelativePath.SEPARATOR in inside

        val note = first.removeSuffix(RelativePath.MARKDOWN_EXTENSION)

        return if (isInFolder) first else note
    }
}
