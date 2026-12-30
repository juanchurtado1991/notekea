package app.notekea.feature.search.domain.index

import app.notekea.core.notes.domain.files.NoteFile

class PlanIndexUseCase {
    operator fun invoke(
        notes: Collection<NoteFile>,
        indexed: List<IndexedNote>,
        version: String
    ): IndexPlan {
        val held = indexed.associateBy { it.file.path }

        val read = notes
            .filter { file ->
                val note = held[file.path]

                note == null ||
                    note.version != version ||
                    !isSameFile(note.file, file)
            }.sortedBy { it.path.value }

        val present = notes.mapTo(HashSet()) { it.path }
        val toRead = read.mapTo(HashSet()) { it.path }

        return IndexPlan(
            read,
            held
                .keys
                .filterNot {
                    it in present
                }.sortedBy { it.value },
            notes.size - read.size,
            held
                .values
                .filter {
                    it.file.path in present && it.file.path !in toRead
                }.mapNotNull { note ->
                    note.skipReason?.let { SkippedNote(note.file.path, it) }
                }.sortedBy { it.path.value }
        )
    }

    private fun isSameFile(indexed: NoteFile, current: NoteFile): Boolean =
        current.size != null &&
            current.modifiedAt != null &&
            current.size == indexed.size &&
            current.modifiedAt == indexed.modifiedAt
}
