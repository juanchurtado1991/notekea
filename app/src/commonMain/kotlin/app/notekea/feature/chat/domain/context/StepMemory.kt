package app.notekea.feature.chat.domain.context

interface StepMemory {
    suspend fun keep(space: String, entry: Int, chunks: List<String>)

    suspend fun ranked(space: String, need: String, entries: Set<Int>, most: Int): List<StepChunk>

    suspend fun forget(space: String)
}
