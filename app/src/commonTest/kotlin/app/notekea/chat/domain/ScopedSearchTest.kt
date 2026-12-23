package app.notekea.chat.domain

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.TurnFrames
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.ModelWordsReader
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.lookup.SearchTool
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnStart
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.TurnRoute
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.putBody
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Asked of one note, a search finds its passages though more notes elsewhere than it looks at are closer. */
class ScopedSearchTest {
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val index = FakeVectorIndex()
    private val embedder = FakeTextEmbedder()
    private val engine = FakeLlmEngine().apply { scoreOf = { _, _ -> 4f } }
    private val search = PassageSearch(embedder, index, cache, engine)

    private val everywhere = (1..CLOSER).map { RelativePath("Other/Rent $it.md") }
    private val notes = (everywhere + LEASE).map { entry(it.value) }

    private suspend fun indexed() {
        everywhere.forEach { put(it, QUERY) }
        put(LEASE, "The rent is due on the fifth of each month, by bank transfer.")
    }

    private suspend fun put(path: RelativePath, body: String) {
        store.texts[path] = body
        index.putBody(embedder, path, body)
    }

    @Test
    fun `the search tool finds the scope's passages`() = runTest {
        indexed()
        val context = ToolContext(VAULT, notes, TurnTask(QUERY), null, scope = setOf(LEASE))
        replyOf(SearchTool(search, cache), context, "query" to QUERY)
        assertEquals(listOf(LEASE), context.passages.map { it.note })
    }

    @Test
    fun `a frame is built from the scope's passages, and the whole vault's when it has none`() = runTest {
        indexed()
        val frames = TurnFrames(TaskFramer(engine, GhostModelJson()), search, VaultGuide(cache))
        val scoped = frames.scoped() as TurnFrames

        val found = listOf(scoped, frames).map { source ->
            source.inputsOf(QUERY, VAULT, listOf(entry(LEASE.value)), emptyList(), false, emptyList(), null).found
        }

        assertEquals(listOf(listOf(LEASE), emptyList()), found)
    }

    @Test
    fun `a turn asked of a note asks for its frame there, and one of the vault for the whole vault's`() = runTest {
        val frames = AskedFrames()
        val start = TurnStart(engine, Toolsets(emptyMap()), VaultGuide(cache), frames, null, null, null)

        listOf(setOf(LEASE), null).forEach { scope ->
            flow<AgentStep> {
                with(start) {
                    started(
                        TurnTask(QUERY),
                        VAULT,
                        notes,
                        ActionContext("2026-11-14"),
                        TurnRoute(WorkKind.ASK, null),
                        emptyList(),
                        ModelWordsReader(engine, GhostModelJson()),
                        null,
                        scope
                    )
                }
            }.collect()
        }

        assertEquals(listOf(true, false), frames.asked)
    }

    // Whether each frame was asked for a scope.
    private class AskedFrames(
        private val isScoped: Boolean = false,
        val asked: MutableList<Boolean> = mutableListOf()
    ) : FrameSource {
        override fun scoped(): FrameSource = AskedFrames(true, asked)

        override suspend fun of(
            task: String,
            vaultPath: String,
            notes: Collection<NoteEntry>,
            memory: List<MemoryLine>,
            isChange: Boolean,
            near: List<RelativePath>,
            today: String?
        ): TaskFrame? {
            asked += isScoped
            return null
        }
    }

    private companion object {
        val LEASE = RelativePath("Contracts/Lease.md")
        const val QUERY = "when is the rent due"
        const val CLOSER = 30
    }
}
