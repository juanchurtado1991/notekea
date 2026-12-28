package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.measureTime

class SearchTimingTest {
    @Test
    fun timing() = runTest(timeout = 9.minutes) {
        val random = Random(1)
        val syllables = listOf("ca", "ro", "mi", "ten", "sol", "re", "ci", "pa", "no", "tes", "in", "gar", "den", "vo", "lu")
        val words = List(4000) { List(2 + random.nextInt(3)) { syllables.random(random) }.joinToString("") } +
            List(12) { listOf("recipe", "recipes", "invoice", "invoices", "garden", "reuniones", "reunión", "note", "notes", "not", "Luis", "Luisa")[it] }

        val store = FakeNoteContentStore()
        val paths = List(2000) { RelativePath("Notes/$it.md") }
        paths.forEach { path -> store.texts[path] = List(500) { words.random(random) }.joinToString(" ") }

        val cache = NoteTextCache(store)
        val passages = PassageSearch(FakeTextEmbedder(), FakeVectorIndex(), cache, FakeLlmEngine())
        val tools = listOf("old" to OldSearchTool(passages, cache), "new" to SearchTool(passages, cache))
        val notes = paths.map { entry(it.value) }

        suspend fun run(tool: ChatTool, query: String): String = tool.run(
            ToolCall(SearchTool.NAME, mapOf(SearchTool.QUERY to query)),
            ToolContext(VAULT, notes, TurnTask(query), null)
        ).forModel

        val out = StringBuilder()
        listOf("recipe", "notes", "garden invoices", "nothingwritesthis").forEach { query ->
            val times = tools.associate { (name, _) -> name to mutableListOf<Long>() }
            repeat(25) {
                tools.forEach { (name, tool) ->
                    times.getValue(name) += measureTime { run(tool, query) }.inWholeMicroseconds
                }
            }
            tools.forEach { (name, tool) ->
                val all = times.getValue(name)
                val later = all.drop(10).sorted()
                out.appendLine("$query | $name | first ${all.first() / 1000} ms | median ${later[later.size / 2] / 1000.0} ms | chars ${run(tool, query).length}")
            }
        }
        File("build/timing.txt").writeText(out.toString())
    }
}
