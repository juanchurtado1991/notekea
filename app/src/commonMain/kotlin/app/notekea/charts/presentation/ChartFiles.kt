package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.ChartName
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createFilled
import app.notekea.core.notes.domain.createMissingFolders
import app.notekea.core.notes.domain.createUnderFreeName
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.notes.domain.nameKeyOf
import kotlinx.coroutines.Job

/**
 * The charts as files, for [ChartsViewModel]: the list while it shows, with the notes that use each, a new chart
 * named, a rename and a copy, and a delete asked before the tree moves it to the trash.
 */
internal class ChartFiles(
    private val host: ChartsHost,
    private val vaultPath: String,
    private val store: NoteContentStore,
    private val files: NoteFileOperations,
    private val codec: ChartCodec,
    private val validateFileName: ValidateFileNameUseCase,
    private val findLinkers: FindLinkersUseCase
) {
    private var isListShown = false
    private var listing: Job? = null
    private var notes: Collection<NoteEntry> = emptyList()
    private var attachments: Collection<RelativePath> = emptyList()

    fun filesChanged(attachments: Collection<RelativePath>) {
        this.attachments = attachments
        val sorted = attachments.filter { it.isChart }.sortedBy { nameKeyOf(it.value) }
        host.reduce { it.copy(sorted) }
        if (isListShown) list()
    }

    fun notesChanged(notes: Collection<NoteEntry>) {
        this.notes = notes
        if (isListShown) list()
    }

    fun listShown(isShown: Boolean) {
        isListShown = isShown
        if (isShown) list()
    }

    // One reading at a time: an older one, ended last, would leave the list as it was.
    private fun list() {
        val paths = host.state.value.paths
        listing?.cancel()

        listing = host.launchLogged(LIST_FAILED) {
            val listed = mutableMapOf<RelativePath, Chart>()
            val unreadable = mutableSetOf<RelativePath>()

            for (path in paths) {
                val chart = host.read(path)
                if (chart == null) unreadable += path else listed[path] = chart
            }

            val usedBy = usersOf(paths.toSet())

            host.reduce {
                it.copy(
                    listed = listed,
                    unreadable = unreadable,
                    isLoading = false,
                    usedBy = usedBy
                )
            }
        }
    }

    private suspend fun usersOf(targets: Set<RelativePath>) = findLinkers(
        vaultPath,
        notes,
        attachments,
        targets
    )

    // The notes are read again when asked: one may have been changed since the list showed.
    fun askDelete(path: RelativePath) {
        host.launchLogged(DELETE_FAILED) {
            val usedBy = usersOf(targets = setOf(path))[path].orEmpty()
            val deletion = ChartDeletion(path, usedBy)
            host.reduce { it.copy(deleting = deletion) }
        }
    }

    // The vault's tree moves it to the trash, as it does any file, and drops its bookmark.
    fun delete() {
        val path = host.state.value.deleting
            ?.path ?: return
        host.reduce { it.copy(deleting = null) }
        host.emit(ChartsEffect.MoveToTrash(path))
    }

    // In the charts' folder; a name already taken is said, not changed: the person chose it.
    fun create(name: String) {
        host.launchLogged(CREATE_FAILED) {
            val trimmed = name.trim()
            val path = files.placeOf(vaultPath, ChartFile.FOLDER).child(trimmed + ChartFile.EXTENSION)

            val refused = refusalOf(trimmed, path, null)
                ?: createMissingFolders(files, vaultPath, ChartFile.FOLDER)?.error
                ?: createFilled(files, store, vaultPath, path, ChartFile.EMPTY).errorOrNull()

            if (refused != null) return@launchLogged host.reduce { it.copy(nameError = refused) }

            host.reduce { current ->
                current.copy(
                    // The tree may have listed the new file already: listed twice, the gallery's grid fails.
                    (current.paths + path).distinct(),
                    isNaming = false,
                    nameError = null
                )
            }

            host.emit(ChartsEffect.OpenChart(path))
        }
    }

    // The vault's charts but [own], and the file at [path] when it is there: the list may not have caught up.
    private suspend fun refusalOf(
        name: String,
        path: RelativePath,
        own: RelativePath?
    ): NotesError? {
        val listed = host.state.value.paths - setOfNotNull(own)
        val onDisk = listOfNotNull(path.takeIf { files.exists(vaultPath, it) })

        return ChartName.refusal(
            name,
            listed + onDisk,
            validateFileName
        )
    }

    // Checked here, so the tree's rename, which has no field on screen for it, only meets the disk's own refusals. The
    // chart's change waiting to be saved is written first ([saveFirst]): later, its old path would be gone.
    fun rename(name: String, saveFirst: suspend (RelativePath) -> Outcome<Unit, NotesError>) {
        val path = host.state.value.renaming ?: return

        host.launchLogged(RENAME_FAILED) {
            val trimmed = name.trim()
            val fileName = trimmed + ChartFile.EXTENSION
            val target = path.folder.child(fileName)
            val isSame = target == path

            // Only its letters' case or how its accents are written changed: the disk of macOS and Windows finds the
            // chart itself under the name.
            val isOwnName = nameKeyOf(target.value) == nameKeyOf(path.value)

            val taken = if (isOwnName) null else refusalOf(trimmed, target, path)
            val refused = taken ?: saveFirst(path).errorOrNull()

            if (refused != null) return@launchLogged host.reduce { it.copy(nameError = refused) }
            host.reduce { it.copy(renaming = null, nameError = null) }
            if (isSame) return@launchLogged
            host.emit(ChartsEffect.Rename(path, fileName))
        }
    }

    // The copy is named as the tree names one ("Orders copy", then "Orders copy 1"), beside the chart. One drawn is
    // copied as it shows: read from its file, the copy would lack the change not saved yet.
    fun duplicate(intent: ChartsIntent.OnDuplicate) {
        host.launchLogged(CREATE_FAILED) {
            val drawn = host.state.value.drawn[intent.path]
            val chart = drawn ?: host.read(intent.path) ?: return@launchLogged
            val name = ChartFile.nameOf(intent.path) + " " + intent.suffix

            val created = createUnderFreeName(
                files,
                vaultPath,
                intent.path.folder,
                name,
                ChartFile.EXTENSION
            ) { createFilled(files, store, vaultPath, it, codec.write(chart)) }

            host.reduce { it.copy(saveError = created.errorOrNull()) }
        }
    }

    private companion object {
        const val LIST_FAILED = "Charts could not be listed"
        const val CREATE_FAILED = "A chart could not be created"
        const val DELETE_FAILED = "A chart could not be deleted"
        const val RENAME_FAILED = "A chart could not be renamed"
    }
}
