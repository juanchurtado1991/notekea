package app.notekea.core.notes.domain.index

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.core.notes.domain.text.NoteSection
import app.notekea.core.notes.domain.text.NoteSections

class ChunkNoteUseCase(private val noteSections: NoteSections) {
    operator fun invoke(note: RelativePath, text: String): List<NoteChunk> {
        val body = NoteDocument.fromText(text).body

        return groups(body = body, sections = noteSections.of(body))
            .flatMap { group ->
                rangesOf(body = body, group = group).map {
                    group.headingPath to it
                }
            }.mapIndexed { index, (headingPath, range) ->
                val chunkText = body.substring(range)

                NoteChunk(
                    note,
                    index,
                    headingPath,
                    range,
                    chunkText,
                    TokenEstimate.of(chunkText)
                )
            }
    }

    private fun groups(body: String, sections: List<NoteSection>): List<NoteSection> {
        val groups = mutableListOf<NoteSection>()

        sections.forEach { section ->
            val last = groups.lastOrNull()

            if (last != null && joins(body, last, section)) {
                groups[groups.lastIndex] = NoteSection(
                    sharedPath(last.headingPath, section.headingPath),
                    last.range.first..section.range.last
                )
            } else {
                groups += section
            }
        }

        return groups
    }

    private fun joins(body: String, group: NoteSection, next: NoteSection): Boolean {
        val shared = sharedPath(group.headingPath, next.headingPath).size

        return ChunkSize.of(body = body, range = group.range) < ChunkSize.MIN &&
            ChunkSize.of(body = body, range = group.range.first..next.range.last) <= ChunkSize.MAX &&
            shared >= group.headingPath.size - 1
    }

    private fun sharedPath(first: List<String>, second: List<String>): List<String> = first
        .zip(other = second)
        .takeWhile { (one, other) -> one == other }
        .map { it.first }

    private fun rangesOf(body: String, group: NoteSection): List<IntRange> {
        val whole = ChunkBlocks.trimmed(body, group.range)

        if (ChunkSize.of(body = body, range = whole) <= ChunkSize.MAX) return listOf(whole)

        val packed = ChunkPacker.pack(body, ChunkBlocks.of(body, group.range))

        return ChunkPacker.overlapped(body, packed)
    }
}
