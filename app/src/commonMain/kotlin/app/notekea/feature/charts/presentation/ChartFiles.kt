package app.notekea.feature.charts.presentation

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.charts.ChartName
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createMissingFolders
import app.notekea.core.notes.domain.files.createUnderFreeName
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.notes.domain.text.createFilled
import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartCodec
import kotlinx.coroutines.Job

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

    fun askDelete(path: RelativePath) {
        host.launchLogged(DELETE_FAILED) {
            val usedBy = usersOf(targets = setOf(path))[path].orEmpty()
            val deletion = ChartDeletion(path, usedBy)
            host.reduce { it.copy(deleting = deletion) }
        }
    }

    fun delete() {
        val path = host.state.value.deleting
            ?.path ?: return
        host.reduce { it.copy(deleting = null) }
        host.emit(ChartsEffect.MoveToTrash(path))
    }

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
                    // The tree may already list the new file; a duplicate path crashes the gallery's grid.
                    (current.paths + path).distinct(),
                    isNaming = false,
                    nameError = null
                )
            }

            host.emit(ChartsEffect.OpenChart(path))
        }
    }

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

    // Pending chart changes are saved first ([saveFirst]): after the rename the old path is gone.
    fun rename(name: String, saveFirst: suspend (RelativePath) -> Outcome<Unit, NotesError>) {
        val path = host.state.value.renaming ?: return

        host.launchLogged(RENAME_FAILED) {
            val trimmed = name.trim()
            val fileName = trimmed + ChartFile.EXTENSION
            val target = path.folder.child(fileName)
            val isSame = target == path

            // A case or accent-form change only: macOS and Windows disks find the chart itself under the new name.
            val isOwnName = nameKeyOf(target.value) == nameKeyOf(path.value)

            val taken = if (isOwnName) null else refusalOf(trimmed, target, path)
            val refused = taken ?: saveFirst(path).errorOrNull()

            if (refused != null) return@launchLogged host.reduce { it.copy(nameError = refused) }
            host.reduce { it.copy(renaming = null, nameError = null) }
            if (isSame) return@launchLogged
            host.emit(ChartsEffect.Rename(path, fileName))
        }
    }

    // A drawn chart is copied as shown: its file may lack changes not saved yet.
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
