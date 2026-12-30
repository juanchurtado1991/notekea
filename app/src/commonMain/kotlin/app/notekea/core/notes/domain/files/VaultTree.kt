package app.notekea.core.notes.domain.files

import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.NoteMetadata

data class VaultTree(
    val folders: Set<RelativePath>,
    val notes: Map<RelativePath, NoteEntry>,
    val attachments: Map<RelativePath, NoteFile> = emptyMap(),
    val isFromCache: Boolean = false
) {
    val documents: List<NoteEntry> by lazy {
        attachments
            .values
            .filter {
                DocumentFormat.of(path = it.path) != null
            }.map { NoteEntry(it, NoteMetadata.NONE) }
    }

    val readable: Collection<NoteEntry> by lazy {
        notes.values + documents
    }

    val charts: List<RelativePath> by lazy {
        attachments.keys.filter { it.isChart }
    }

    operator fun contains(path: RelativePath): Boolean =
        path in notes ||
            path in attachments ||
            path in folders

    fun fileCountIn(folder: RelativePath): Int = notes.keys.count {
        it.isWithin(folder)
    } + attachments.keys.count { it.isWithin(folder) }

    fun withFolder(path: RelativePath): VaultTree = copy(folders + ancestorsAndSelf(path))

    fun withNote(note: NoteEntry): VaultTree {
        val path = note.file.path

        val parentFolders = path.parent?.let { ancestorsAndSelf(it) }.orEmpty()

        val knownFolders = folders.takeIf { it.containsAll(parentFolders) }

        if (knownFolders != null && notes[path] == note) return this

        return copy(knownFolders ?: (folders + parentFolders), notes + (path to note))
    }

    fun withAttachment(file: NoteFile): VaultTree {
        val parentFolders = file.path.parent
            ?.let { ancestorsAndSelf(it) }
            .orEmpty()

        val knownFolders = folders.takeIf { it.containsAll(parentFolders) }

        if (knownFolders != null && attachments[file.path] == file) return this

        return copy(knownFolders ?: (folders + parentFolders), attachments = attachments + (file.path to file))
    }

    fun renamed(from: RelativePath, to: RelativePath): VaultTree {
        val withMovedFolders = folders
            .filter { it.isWithin(from) }
            .fold(without(from)) { tree, folder ->
                tree.withFolder(folder.rebased(from, to))
            }

        val withMovedNotes = notes
            .values
            .filter { it.file.path.isWithin(from) }
            .fold(withMovedFolders) { tree, note ->
                tree.withNote(note.copy(note.file.copy(note.file.path.rebased(from, to))))
            }

        return attachments
            .values
            .filter { it.path.isWithin(from) }
            .fold(withMovedNotes) { tree, file ->
                tree.withAttachment(file.copy(file.path.rebased(from, to)))
            }
    }

    fun without(path: RelativePath): VaultTree = when {
        !path.isRoot && path !in folders -> {
            if (path in notes || path in attachments) {
                copy(notes = notes - path, attachments = attachments - path)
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

    private fun ancestorsAndSelf(path: RelativePath): Set<RelativePath> =
        (sequenceOf(path).filterNot { it.isRoot } + path.ancestors).toSet()

    companion object {
        val EMPTY = VaultTree(emptySet(), emptyMap())

        fun fromNotes(notes: List<NoteEntry>): VaultTree {
            val folders = notes.flatMap { it.file.path.ancestors }

            return VaultTree(folders.toSet(), notes.associateBy { it.file.path })
        }
    }
}
