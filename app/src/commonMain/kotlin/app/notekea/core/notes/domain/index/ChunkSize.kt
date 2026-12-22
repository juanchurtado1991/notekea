package app.notekea.core.notes.domain.index

/** Chunk sizes in estimated tokens ([TokenEstimate]). */
object ChunkSize {
    const val MIN = 200
    const val TARGET = 300
    const val MAX = 400
    const val OVERLAP = 60

    fun of(
        body: String,
        range: IntRange
    ): Int = TokenEstimate.of(body.substring(range))
}
