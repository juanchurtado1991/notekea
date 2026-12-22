package app.notekea.core.notes.domain

import app.notekea.core.documents.domain.DocumentFormat

/**
 * The notes, other files ([attachments]) and folders of a vault, kept flat (keyed by path) so one change from the file
 * watcher is applied without rebuilding anything. Adding an entry adds its missing parent folders; removing a folder
 * removes what is inside it. [isFromCache] marks the tree remembered from the last run.
 */
data class VaultTree(
    val folders: Set<RelativePath>,
    val notes: Map<RelativePath, NoteEntry>,
    val attachments: Map<RelativePath, NoteFile> = emptyMap(),
    val isFromCache: Boolean = false
) {
    /**
     * The documents among the other files (4.5: PDF, Word, EPUB…), as entries with no metadata, so the index, the chat
     * and search read them beside the notes.
     */
    val documents: List<NoteEntry> by lazy {
        attachments
            .values
            .filter {
                DocumentFormat.of(path = it.path) != null
            }.map { NoteEntry(it, NoteMetadata.NONE) }
    }

    /** Notes and documents: what the index and the chat read. */
    val readable: Collection<NoteEntry> by lazy {
        notes.values + documents
    }

    /** The vault's charts (`.canvas`): files beside its notes, which the chat may draw, change and put in a note. */
    val charts: List<RelativePath> by lazy {
        attachments.keys.filter { it.isChart }
    }

    /** Whether [path] is one of the vault's notes, other files or folders. */
    operator fun contains(path: RelativePath): Boolean =
        path in notes ||
            path in attachments ||
            path in folders

    /** How many notes and other files are inside [folder], counting its subfolders. */
    fun fileCountIn(folder: RelativePath): Int = notes.keys.count {
        it.isWithin(folder)
    } + attachments.keys.count { it.isWithin(folder) }

    fun withFolder(path: RelativePath): VaultTree = copy(
        folders + ancestorsAndSelf(path)
    )

    fun withNote(note: NoteEntry): VaultTree {
        val path = note.file.path

        val parentFolders = path.parent?.let { ancestorsAndSelf(it) }.orEmpty()

        val knownFolders = folders.takeIf { it.containsAll(parentFolders) }

        // A watcher event for a note already known as it is changes nothing: the same tree, no copy.
        if (knownFolders != null && notes[path] == note) return this

        return copy(
            knownFolders ?: (folders + parentFolders),
            notes + (path to note)
        )
    }

    fun withAttachment(file: NoteFile): VaultTree {
        val parentFolders = file.path.parent
            ?.let { ancestorsAndSelf(it) }
            .orEmpty()

        val knownFolders = folders.takeIf { it.containsAll(parentFolders) }

        if (knownFolders != null && attachments[file.path] == file) return this

        return copy(
            knownFolders ?: (folders + parentFolders),
            attachments = attachments + (file.path to file)
        )
    }

    /**
     * The tree after [from] was renamed or moved to [to]: a note keeps its metadata and a folder takes its whole
     * content along, so the change shows at once instead of waiting for the file watcher.
     */
    fun renamed(from: RelativePath, to: RelativePath): VaultTree {
        val withMovedFolders = folders
            .filter { it.isWithin(from) }
            .fold(without(from)) { tree, folder ->
                tree.withFolder(
                    folder.rebased(from, to)
                )
            }

        val withMovedNotes = notes
            .values
            .filter { it.file.path.isWithin(from) }
            .fold(withMovedFolders) { tree, note ->
                tree.withNote(
                    note.copy(
                        note.file.copy(
                            note.file.path.rebased(from, to)
                        )
                    )
                )
            }

        return attachments
            .values
            .filter { it.path.isWithin(from) }
            .fold(withMovedNotes) { tree, file ->
                tree.withAttachment(
                    file.copy(
                        file.path.rebased(from, to)
                    )
                )
            }
    }

    fun without(path: RelativePath): VaultTree = when {
        // Only a folder has entries inside it: a note or file goes alone, and an unknown path changes nothing.
        !path.isRoot && path !in folders -> {
            if (path in notes || path in attachments) {
                copy(
                    notes = notes - path,
                    attachments = attachments - path
                )
            } else {
                this
            }
        }

        else -> {
            withoutFolder(path)
        }
    }

    private fun withoutFolder(folder: RelativePath): VaultTree = copy(
        folders.filterNot { it.isWithin(folder) }.toSet(),
        notes.filterKeys {
            !it.isWithin(folder)
        },
        attachments.filterKeys {
            !it.isWithin(folder)
        }
    )

    private fun ancestorsAndSelf(path: RelativePath): Set<RelativePath> = generateSequence(
        seed = path
    ) { it.parent }.filterNot { it.isRoot }.toSet()

    companion object {
        val EMPTY = VaultTree(emptySet(), emptyMap())

        /** The tree that holds [notes] and the folders above them, built in one pass (no empty folders). */
        fun fromNotes(notes: List<NoteEntry>): VaultTree {
            val folders = notes.flatMap { note ->
                generateSequence(seed = note.file.path.parent) { it.parent }
                    .takeWhile {
                        !it.isRoot
                    }.toList()
            }

            return VaultTree(
                folders.toSet(),
                notes.associateBy { it.file.path }
            )
        }
    }
}
