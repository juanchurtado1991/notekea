package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Updates the web sources under a folder or a note: each clipped page is read
 * again and, when its article changed, the note's original text is replaced, what was written above it kept; a
 * section's pages that are new become notes in its folder and join its index. A page that cannot be read is left.
 */
class UpdateWebSourcesUseCase(
    private val clipWebPage: ClipWebPageUseCase,
    private val findSection: FindSectionUseCase,
    private val attachmentStore: AttachmentStore,
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations
) {
    operator fun invoke(
        vaultPath: String,
        target: RelativePath,
        today: String
    ): Flow<UpdateStep> = flow {
        val sections = sectionsOf(vaultPath, target)

        val total = sections.sumOf { it.notes.size }
        var done = 0
        var report = UpdateStep.Done()

        sections.forEach { section ->
            val result = UpdatedSection(
                section = section,
                tools = this@UpdateWebSourcesUseCase,
                vaultPath = vaultPath,
                today = today
            ).run { url ->
                emit(
                    UpdateStep.Reading(
                        done,
                        total.coerceAtLeast(done + 1),
                        url
                    )
                )

                done++
            }

            report = report.copy(
                report.updated + result.updated,
                report.originals + result.originals,
                report.added + result.added,
                report.unchanged + result.unchanged,
                report.failed + result.failed
            )
        }

        emit(report)
    }

    /** The article of the page at [url] as a clip, without notes; null when it cannot be read. */
    internal suspend fun clipOf(url: String, withNotes: Boolean = false): WebClip? {
        var last: ClipStep = ClipStep.Fetching
        clipWebPage(url = url, withNotes = withNotes).collect { last = it }
        return (last as? ClipStep.Done)?.clip
    }

    /** The pages the section of the page at [url] has now, [levels] deep; none when it cannot be read. */
    internal suspend fun pagesOf(
        url: String,
        levels: Int
    ): List<String> = findSection(url, levels).valueOrNull()?.urls.orEmpty()

    internal suspend fun read(
        vaultPath: String,
        path: RelativePath
    ): String? = noteContentStore.read(vaultPath, path)

    internal suspend fun write(
        vaultPath: String,
        path: RelativePath,
        text: String
    ): Boolean = noteContentStore.write(
        vaultPath = vaultPath,
        path = path,
        content = text
    ) is Outcome.Success

    /** A new note at [path]; false, and nothing written, when something is there already. */
    internal suspend fun create(vaultPath: String, path: RelativePath, text: String): Boolean {
        path.parent?.let { noteFileOperations.createFolder(vaultPath, it) }
        val created = noteFileOperations.createFile(vaultPath, path)
        if (created is Outcome.Failure) return false
        return write(vaultPath, path, text)
    }

    // The clipped notes [target] names, by section: a page clipped alone is a section of one, and a note inside a
    // section's folder stands for its whole section, whose pages are cleaned of the site's menus together.
    internal suspend fun sectionsOf(vaultPath: String, target: RelativePath): List<SourceSection> {
        if (!WebSourcesFolder.holds(target)) return emptyList()

        val files = attachmentStore.files(vaultPath).valueOrNull().orEmpty()

        val notes = files.filter {
            it.isMarkdown && WebSourcesFolder.holds(it)
        }

        val isAll = target.value.equals(WebSourcesFolder.PATH.value, true)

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
                    WebSourcesFolder.PATH.child(key),
                    read,
                    read.firstOrNull {
                        it.path.parent?.let(WebSourcesFolder::isItself) == true
                    },
                    paths.map { it.nameWithoutExtension.lowercase() }.toSet()
                )
            }.filter { it.notes.isNotEmpty() }
    }

    // "Web sources/Docs.md" and "Web sources/Docs/Page.md" are both of the section "Docs".
    private fun keyOf(path: RelativePath): String {
        val inside = path.value.drop(WebSourcesFolder.PATH.value.length + RelativePath.SEPARATOR.length)

        val first = inside.substringBefore(RelativePath.SEPARATOR)

        val isInFolder = RelativePath.SEPARATOR in inside

        val note = first.removeSuffix(RelativePath.MARKDOWN_EXTENSION)

        return if (isInFolder) first else note
    }
}
