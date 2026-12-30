package app.notekea.search.eval

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.notes.data.LuceneVectorIndex
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NaturalNameComparator
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.search.domain.SearchNoteContentUseCase
import app.notekea.feature.search.domain.SearchPassagesUseCase
import app.notekea.feature.search.domain.index.FakeIndexStateStore
import app.notekea.feature.search.domain.index.IndexVaultUseCase
import app.notekea.feature.search.domain.index.PlanIndexUseCase
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking

/**
 * Recall@5 of hybrid search on the evaluation set, on the bundled model and the real index, as [SearchPassagesUseCase]
 * answers a person: a question is answered when one of its notes is among the first five results. The report, with the
 * questions missed, is written to [REPORT]. Below the agreed baseline the test fails.
 */
class RetrievalEvalRealModelTest {
    private val dispatchers = JvmAppDispatchers()
    private val embedder = LlamaTextEmbedder(
        System.getProperty(MODEL_PROPERTY),
        Files.createTempDirectory("notekea-natives").toString()
    )

    @AfterTest
    fun closeEmbedder() = embedder.close()

    @Test
    fun `search answers the evaluation set at or above the baseline`() = runBlocking {
        val questions = RetrievalEvalSet.read().questions

        val measured = questions.groupBy { it.vault }.map { (vault, asked) ->
            measure(vault, asked)
        }

        File(REPORT).run {
            parentFile.mkdirs()

            writeText(
                measured.joinToString(separator = "\n\n") { it.report() } + "\n"
            )
        }

        println(File(REPORT).readText())

        measured.forEach { result ->
            val baseline = BASELINES.getValue(result.vault)

            assertTrue(
                result.recall >= baseline,
                "${result.vault}: ${result.recall} < $baseline"
            )
        }
    }

    private suspend fun measure(vault: String, asked: List<RetrievalQuestion>): RetrievalMeasure {
        val indexed = EvalVault.of(vault, embedder, dispatchers)

        val cache = NoteTextCache(
            indexed.store
        )

        val stripper = MarkdownLineStripper()

        val search = SearchPassagesUseCase(
            embedder,
            indexed.index,
            cache,
            stripper,
            SearchNoteContentUseCase(
                cache,
                NaturalNameComparator(),
                stripper,
                dispatchers
            )
        )

        val missed = asked.filterNot { question ->
            val found = (search(indexed.path, indexed.notes, question.question) as Outcome.Success).value

            found.take(n = RECALL_AT).any {
                it.note.file.path.value in question.notes
            }
        }

        return RetrievalMeasure(vault, asked.size, missed)
    }

    private companion object {
        const val MODEL_PROPERTY = "notekea.embedding.model"
        const val RECALL_AT = 5
        const val REPORT = "build/reports/retrieval-eval.txt"
        val BASELINES = mapOf(
            RetrievalEvalSet.SAMPLE_VAULT to 0.92,
            RetrievalEvalSet.GHOST_VAULT to 0.86
        )
    }
}
