package app.notekea.core.notes.domain

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The open vault's note texts, one copy for everything that reads them: a note is read again when its size or date
 * differs or is unknown. The vault's tree drops the removed notes ([keepOnly]) and lets it all go when the vault
 * closes ([close]). Missing notes are read in parallel batches.
 */
class NoteTextCache(private val contentStore: NoteContentStore) {
    // By vault: while one window switches vaults, the next opens before the last closes.
    private val vaults = MutableStateFlow(emptyMap<String, KeptTexts>())

    /** An unreadable note is left out. */
    suspend fun textsOf(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Map<RelativePath, NoteText> {
        // Held for the whole read: one that ends after its vault closed writes here, where nothing looks any more.
        val kept = keptOf(vaultPath)

        val stale = kept.lock.withLock {
            notes.filter { note ->
                kept.entries[note.file.path]?.isFreshFor(file = note.file) != true
            }
        }

        stale.chunked(size = READ_BATCH).forEach { batch ->
            val read = coroutineScope {
                batch
                    .map { note ->
                        async {
                            note.file to read(vaultPath, note.file.path)
                        }
                    }.awaitAll()
            }

            kept.lock.withLock {
                read.forEach { (file, text) ->
                    kept.entries[file.path] = Entry(file, text)
                }
            }
        }

        return kept.lock.withLock {
            notes
                .mapNotNull { note ->
                    kept.entries[note.file.path]?.text?.let {
                        note.file.path to it
                    }
                }.toMap()
        }
    }

    /** The body of the one [note]; null when it cannot be read. */
    suspend fun bodyOf(vaultPath: String, note: NoteEntry): String? =
        textsOf(vaultPath, listOf(note))[note.file.path]?.body

    /** The vault's notes are now [notes]: the text of any other is dropped. */
    suspend fun keepOnly(vaultPath: String, notes: Set<RelativePath>) {
        val kept = keptOf(vaultPath)
        kept.lock.withLock { kept.entries.keys.retainAll(notes) }
    }

    fun close(vaultPath: String) = vaults.update { it - vaultPath }

    private fun keptOf(vaultPath: String): KeptTexts = vaults
        .updateAndGet { if (vaultPath in it) it else it + (vaultPath to KeptTexts()) }
        .getValue(vaultPath)

    private suspend fun read(
        vaultPath: String,
        path: RelativePath
    ): NoteText? = contentStore.read(vaultPath, path)?.let { text ->
        val body = NoteDocument.fromText(text).body

        NoteText(
            body,
            TextFolder.foldInPlace(body)
        )
    }

    private class KeptTexts {
        val lock = Mutex()
        val entries = mutableMapOf<RelativePath, Entry>()
    }

    /** [text] is null when the note could not be read, so it is retried only once it changes. */
    private class Entry(
        val file: NoteFile,
        val text: NoteText?
    ) {
        fun isFreshFor(file: NoteFile): Boolean =
            file.size != null &&
                file.modifiedAt != null &&
                file == this.file
    }

    companion object {
        private const val READ_BATCH = 32
    }
}
