package app.notekea.feature.search.domain.index

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.IndexError
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.index.embedChunks
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class IndexVaultUseCase(
    private val planIndex: PlanIndexUseCase,
    private val chunkNote: ChunkNoteUseCase,
    private val noteContentStore: NoteContentStore,
    private val textEmbedder: TextEmbedder,
    private val vectorIndex: VectorIndex,
    private val indexStateStore: IndexStateStore
) {
    /** Changing model, chunking or how words are read indexes every note again. */
    val version: String get() = "$embeddingVersion$WORDS$WORDS_VERSION"

    private val embeddingVersion: String get() = "${textEmbedder.modelId}/chunks-$CHUNKING_VERSION"

    operator fun invoke(vaultPath: String, notes: Collection<NoteFile>): Flow<IndexProgress> = flow {
        val held = indexStateStore.read(vaultPath)

        val plan = planIndex(notes, held, version)

        if (isDamaged(vaultPath, held)) {
            return@flow emit(IndexProgress(notes.size, error = IndexRunError.Damaged))
        }

        plan.remove.forEach { path ->
            val removed = vectorIndex.remove(vaultPath = vaultPath, note = path)

            if (removed is Outcome.Failure) {
                return@flow emit(IndexProgress(notes.size, error = runErrorOf(removed.error)))
            }

            indexStateStore.delete(vaultPath, path)
        }

        val indexed = held.filter { it.skipReason == null }.associateBy { it.file.path }

        var progress = IndexProgress(
            plan.read.size + plan.unchanged,
            plan.unchanged,
            skipped = plan.skipped
        )

        emit(progress)

        for (file in plan.read) {
            val step = indexGuarded(
                vaultPath,
                file,
                indexed[file.path]
            )

            progress = progress.after(step, file.path)

            emit(progress)
            if (progress.error != null) return@flow
        }

        emit(progress.copy(isFinished = true))
    }

    private suspend fun indexGuarded(
        vaultPath: String,
        file: NoteFile,
        held: IndexedNote?
    ): NoteStep = try {
        indexNote(vaultPath, file, held)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (exception: Exception) {
        NoteStep.Skipped(SkipReason.FAILED, exception)
    }

    private suspend fun indexNote(vaultPath: String, file: NoteFile, held: IndexedNote?): NoteStep {
        if ((file.size ?: 0) > MAX_NOTE_BYTES) {
            return leftOut(
                vaultPath,
                file,
                NO_HASH,
                SkipReason.TOO_LARGE
            )
        }

        val text = noteContentStore.read(vaultPath, file.path)
            ?: return NoteStep.Skipped(SkipReason.UNREADABLE)

        val hash = ContentHash.of(text)
        val sameText = held?.takeIf { it.contentHash == hash }

        val step = when {
            sameText?.version == version -> NoteStep.Unchanged
            sameText?.version?.substringBefore(WORDS) == embeddingVersion -> putAgain(vaultPath, file, text)
            else -> embedAndPut(vaultPath, file, text)
        }

        if (step is NoteStep.Indexed || step is NoteStep.Unchanged) {
            indexStateStore.save(vaultPath, IndexedNote(file, hash, version))
        }

        val isTooLong = step is NoteStep.Skipped && step.reason == SkipReason.TOO_LONG

        return if (isTooLong) leftOut(vaultPath, file, hash, SkipReason.TOO_LONG) else step
    }

    private suspend fun leftOut(
        vaultPath: String,
        file: NoteFile,
        hash: String,
        reason: SkipReason
    ): NoteStep {
        val removed = vectorIndex.remove(vaultPath = vaultPath, note = file.path)
        if (removed is Outcome.Failure) return NoteStep.Failed(runErrorOf(removed.error))

        indexStateStore.save(
            vaultPath,
            IndexedNote(
                file,
                hash,
                version,
                reason
            )
        )

        return NoteStep.Skipped(reason)
    }

    private suspend fun putAgain(vaultPath: String, file: NoteFile, text: String): NoteStep {
        val vectors = vectorIndex.vectorsOf(vaultPath, file.path).valueOrNull().orEmpty()

        val kept = chunkNote(file.path, text).filter { it.index in vectors }
        if (kept.isEmpty()) return embedAndPut(vaultPath, file, text)
        return put(vaultPath, file, kept, kept.map { vectors.getValue(it.index) })
    }

    private suspend fun embedAndPut(vaultPath: String, file: NoteFile, text: String): NoteStep {
        val chunks = chunkNote(file.path, text)

        val title = file.path.nameWithoutExtension

        val (kept, vectors) = when (
            val embedded = embedChunks(
                textEmbedder,
                title,
                chunks
            )
        ) {
            is Outcome.Success -> embedded.value.unzip()
            is Outcome.Failure -> return failedEmbedding(embedded.error)
        }

        return put(vaultPath, file, kept, vectors)
    }

    private suspend fun put(
        vaultPath: String,
        file: NoteFile,
        chunks: List<NoteChunk>,
        vectors: List<FloatArray>
    ): NoteStep = when (val written = vectorIndex.put(vaultPath, file.path, chunks, vectors)) {
        is Outcome.Success -> NoteStep.Indexed
        is Outcome.Failure -> NoteStep.Failed(runErrorOf(written.error))
    }

    // With no note to write nothing else would open the index, and every search would fail without a cause.
    private suspend fun isDamaged(vaultPath: String, held: List<IndexedNote>): Boolean {
        val indexed = held.firstOrNull { it.skipReason == null } ?: return false
        val opened = vectorIndex.vectorsOf(vaultPath, indexed.file.path)
        return opened is Outcome.Failure && opened.error == IndexError.Damaged
    }

    private fun runErrorOf(error: IndexError): IndexRunError =
        if (error == IndexError.Damaged) IndexRunError.Damaged else IndexRunError.Index

    private fun failedEmbedding(error: EmbeddingError): NoteStep = when (error) {
        is EmbeddingError.TextTooLong -> NoteStep.Skipped(SkipReason.TOO_LONG)
        else -> NoteStep.Failed(IndexRunError.Model)
    }

    private fun IndexProgress.after(step: NoteStep, path: RelativePath): IndexProgress = when (step) {
        NoteStep.Indexed -> copy(done = done + 1, indexed = indexed + 1)
        NoteStep.Unchanged -> copy(done = done + 1)
        is NoteStep.Skipped -> copy(done = done + 1, skipped = skipped + SkippedNote(path, step.reason, step.cause))
        is NoteStep.Failed -> copy(error = step.error)
    }

    private sealed interface NoteStep {
        data object Indexed : NoteStep

        data object Unchanged : NoteStep

        data class Skipped(val reason: SkipReason, val cause: Throwable? = null) : NoteStep

        data class Failed(val error: IndexRunError) : NoteStep
    }

    companion object {
        const val MAX_NOTE_BYTES = 5L * 1024 * 1024

        private const val NO_HASH = ""

        // Raise it when ChunkNoteUseCase cuts notes differently, so every note is chunked again.
        private const val CHUNKING_VERSION = 2

        // Raise it when the index reads words differently, so no note keeps the old ones.
        private const val WORDS = "/words-"
        private const val WORDS_VERSION = 2
    }
}
