package app.notekea.feature.chat.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.index.putBody
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.TaskFramer
import app.notekea.feature.chat.domain.frame.TurnFrames
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.lookup.SearchTool
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnStart
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.TurnRoute
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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
        val source = TurnFrames(TaskFramer(engine, GhostModelJson()), search, VaultGuide(cache))
        val lease = listOf(entry(LEASE.value))

        val found = listOf(true, false).map { isScoped ->
            source.inputsOf(TurnTask(QUERY), VAULT, lease, emptyList(), false, emptyList(), null, isScoped).found
        }

        assertEquals(listOf(listOf(LEASE), emptyList()), found)
    }

    @Test
    fun `a turn asked of a note asks for its frame there, and one of the vault for the whole vault's`() = runTest {
        val asked = mutableListOf<Boolean>()

        val frames = FrameSource { _, _, _, _, _, _, isScoped, _ ->
            asked += isScoped
            null
        }

        val guide = VaultGuide(cache)
        val start = TurnStart(engine, GhostModelJson(), Toolsets(emptyMap()), guide, frames, null, null, null)

        listOf(setOf(LEASE), null).forEach { scope ->
            start.frameOf(
                TurnTask(QUERY),
                VAULT,
                notes,
                ActionContext("2026-11-14"),
                TurnRoute(WorkKind.ASK, null),
                emptyList(),
                null,
                scope
            )
        }

        assertEquals(listOf(true, false), asked)
    }

    private companion object {
        val LEASE = RelativePath("Contracts/Lease.md")
        const val QUERY = "when is the rent due"
        const val CLOSER = 30
    }
}
