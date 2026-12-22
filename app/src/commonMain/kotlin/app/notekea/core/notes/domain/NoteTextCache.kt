package app.notekea.core.notes.domain

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One vault's note texts kept between searches: a note is read again when its size or date differs or is unknown, and
 * removed notes are dropped. Missing notes are read in parallel batches.
 */
class NoteTextCache(private val contentStore: NoteContentStore) {
    private val lock = Mutex()
    private val entries = mutableMapOf<RelativePath, Entry>()

    /** An unreadable note is left out. */
    suspend fun textsOf(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Map<RelativePath, NoteText> {
        lock.withLock {
            entries.keys.retainAll(notes.mapTo(HashSet()) { it.file.path })
        }

        return freshTexts(vaultPath, notes)
    }

    /** The body of the one [note], the others kept; null when it cannot be read. */
    suspend fun bodyOf(vaultPath: String, note: NoteEntry): String? =
        freshTexts(vaultPath, listOf(note))[note.file.path]?.body

    private suspend fun freshTexts(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Map<RelativePath, NoteText> {
        val stale = lock.withLock {
            notes.filter { note ->
                entries[note.file.path]?.isFreshFor(file = note.file) != true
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

            lock.withLock {
                read.forEach { (file, text) ->
                    entries[file.path] = Entry(file, text)
                }
            }
        }

        return lock.withLock {
            notes
                .mapNotNull { note ->
                    entries[note.file.path]?.text?.let {
                        note.file.path to it
                    }
                }.toMap()
        }
    }

    private suspend fun read(
        vaultPath: String,
        path: RelativePath
    ): NoteText? = contentStore.read(vaultPath, path)?.let { text ->
        val body = NoteDocument.fromText(text).body

        NoteText(
            body,
            TextFolder.fold(body)
        )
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
