package app.notekea.feature.tree.domain.watch

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.files.VaultTree
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** The watcher starts before the first scan so no change is missed; a failed scan ends the flow. */
class ObserveVaultTreeUseCase(
    private val noteScanner: NoteScanner,
    private val noteMetadataReader: NoteMetadataReader,
    private val fileWatcher: FileWatcher,
    private val noteMetadataCache: NoteMetadataCache
) {
    operator fun invoke(vaultPath: String): Flow<Outcome<VaultTree, NotesError>> = channelFlow {
        val changes = Channel<VaultChange>(Channel.UNLIMITED)

        val watching = launch {
            fileWatcher.watch(vaultPath = vaultPath).collect { changes.send(it) }
        }

        val cached = VaultTree.fromNotes(noteMetadataCache.read(vaultPath))

        if (cached.notes.isNotEmpty()) {
            send(Outcome.Success(cached.copy(isFromCache = true)))
        }

        var saved = cached

        var tree = scanOrReport(vaultPath, cached)

        while (tree != null) {
            send(Outcome.Success(tree))

            saveChanges(vaultPath, saved, tree)

            saved = tree
            val batch = receiveBatch(changes)

            tree = if (needsRescan(batch)) {
                scanOrReport(vaultPath, tree)
            } else {
                applyChanges(vaultPath, tree, batch)
            }
        }

        watching.cancel()
    }

    private suspend fun applyChanges(
        vaultPath: String,
        tree: VaultTree,
        batch: List<VaultChange>
    ): VaultTree = batch
        .mapNotNull { pathOf(it) }
        .distinct()
        .fold(withoutOldNames(tree, batch)) { current, path ->
            val isOldCase = isOldName(path, batch)

            if (isOldCase) return@fold current

            val file = noteScanner.stat(vaultPath, path)

            when {
                file == null -> current.without(path)
                path.isMarkdown -> current.withNote(entryOf(vaultPath, file))
                else -> current.withAttachment(file)
            }
        }

    private suspend fun entryOf(vaultPath: String, file: NoteFile): NoteEntry {
        val metadata = noteMetadataReader.read(vaultPath, file.path)

        // An unreadable note is kept without its size, so it is never trusted as unchanged and is read again.
        return if (metadata != null) {
            NoteEntry(file, metadata)
        } else {
            NoteEntry(file.copy(size = null), NoteMetadata.NONE)
        }
    }

    private fun needsRescan(batch: List<VaultChange>): Boolean = batch.any {
        it == VaultChange.Overflow || (it is VaultChange.Created && it.isFolder)
    }

    // A case-only or accent-only rename comes as delete plus create; on insensitive disks the old name still answers.
    private fun isOldName(path: RelativePath, batch: List<VaultChange>): Boolean {
        val isDeleted = batch.any {
            it is VaultChange.Deleted && it.path == path
        }

        return isDeleted && batch.any { change ->
            val created = (change as? VaultChange.Created)?.path

            created != null &&
                created != path &&
                nameKeyOf(created.value) == nameKeyOf(path.value)
        }
    }

    private fun withoutOldNames(tree: VaultTree, batch: List<VaultChange>): VaultTree = batch
        .filterIsInstance<VaultChange.Deleted>()
        .map { it.path }
        .filter { isOldName(it, batch) }
        .fold(tree) { current, path -> current.without(path) }

    private fun pathOf(change: VaultChange): RelativePath? = when (change) {
        is VaultChange.Created -> change.path
        is VaultChange.Deleted -> change.path
        is VaultChange.Modified -> change.path
        VaultChange.Overflow -> null
    }

    private suspend fun readEntries(
        vaultPath: String,
        files: List<NoteFile>,
        previous: VaultTree
    ): List<NoteEntry> = coroutineScope {
        val permits = Semaphore(MAX_PARALLEL_READS)

        // Only a changed note starts a coroutine, so rescanning a barely changed vault stays cheap.
        files
            .map { file ->
                val known = previous.notes[file.path]?.takeIf {
                    isUnchanged(it.file, file)
                }

                known?.let { CompletableDeferred(it) }
                    ?: async {
                        permits.withPermit { entryOf(vaultPath, file) }
                    }
            }.awaitAll()
    }

    private suspend fun saveChanges(vaultPath: String, saved: VaultTree, current: VaultTree) {
        val upserted = current.notes.values.filter {
            saved.notes[it.file.path] != it
        }

        val removed = saved.notes.keys.filterNot {
            it in current.notes
        }

        val hasChanges = upserted.isNotEmpty() || removed.isNotEmpty()

        if (hasChanges) {
            noteMetadataCache.update(vaultPath, upserted, removed)
        }
    }

    private suspend fun receiveBatch(changes: Channel<VaultChange>): List<VaultChange> {
        val first = changes.receive()
        delay(BATCH_WINDOW)
        return listOf(first) + generateSequence { changes.tryReceive().getOrNull() }
    }

    private suspend fun ProducerScope<Outcome<VaultTree, NotesError>>.scanOrReport(
        vaultPath: String,
        previous: VaultTree
    ): VaultTree? = when (val scanned = noteScanner.scan(vaultPath)) {
        is Outcome.Failure -> {
            send(scanned)
            null
        }

        is Outcome.Success -> {
            val entries = readEntries(
                vaultPath,
                scanned.value.files,
                previous
            )

            VaultTree(
                scanned.value.folders,
                entries.associateBy { it.file.path },
                scanned.value.attachments.associateBy { it.path }
            )
        }
    }

    private fun isUnchanged(known: NoteFile, current: NoteFile): Boolean =
        known.size != null &&
            known.modifiedAt != null &&
            known == current

    companion object {
        const val MAX_PARALLEL_READS = 16
        val BATCH_WINDOW = 100.milliseconds
    }
}
