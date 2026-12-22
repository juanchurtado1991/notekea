package app.notekea.chat.eval

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReplyCacheTest {
    private val folder = Files.createTempDirectory("notekea-replies")
    private val engine = FakeLlmEngine()
    private val cache = cacheOf(MODEL)

    init {
        engine.reply = { "reply ${engine.generated.size}" }
    }

    @Test
    fun `a call made again is read from disk, in another round too`() = runTest {
        val first = written(cache)
        val again = written(cache)
        val later = written(cacheOf(MODEL))

        assertEquals("reply 1", first)

        assertEquals(
            listOf(first, first),
            listOf(again, later)
        )

        assertEquals(1, engine.generated.size)

        assertEquals("replies kept 1, asked 1", cache.counts)
    }

    @Test
    fun `whatever decides a reply asks the model again`() = runTest {
        val options = listOf(
            GenerationOptions(),
            GenerationOptions(9),
            GenerationOptions(temperature = 0f),
            GenerationOptions(seed = 7),
            GenerationOptions(jsonSchema = "{}")
        )

        options.forEach { written(cache, options = it) }

        written(cache, task = "another task")

        written(cache, "another system")

        written(cacheOf("another model"))

        assertEquals(
            options.size + 3,
            engine.generated.size
        )
    }

    @Test
    fun `two calls cut at another place are not one`() = runTest {
        written(cache, "ab", "c")
        written(cache, "a", "bc")
        assertEquals(2, engine.generated.size)
    }

    @Test
    fun `a reply that failed is not kept`() = runTest {
        engine.failure = LlmError.EngineFailed
        assertFailsWith<LlmException> { written(cache) }
        engine.failure = null
        assertEquals("reply 2", written(cache))
    }

    @Test
    fun `each round's counts are written a line each`() = runTest {
        written(cache)
        cache.note()
        written(cache)
        cache.note()

        assertEquals(
            listOf("replies kept 0, asked 1", "replies kept 1, asked 1"),
            Files.readAllLines(folder.resolve(ReplyCache.ROUNDS))
        )
    }

    @Test
    fun `replay-only, a call with no kept reply never reaches the model and fails the round`() = runTest {
        written(cache)

        val replay = ReplyCache(
            engine,
            folder,
            MODEL,
            true
        )

        written(replay)
        assertFailsWith<LlmException> { written(replay, task = "another task") }
        assertEquals(1, engine.generated.size)
        assertEquals("replies kept 1, asked 0, missed 1", replay.counts)
        assertFailsWith<IllegalStateException> { replay.note() }

        assertEquals(
            1,
            Files.list(folder.resolve(ReplyCache.MISSES)).count()
        )
    }

    private fun cacheOf(model: String) = ReplyCache(engine, folder, model)

    private suspend fun written(
        cache: ReplyCache,
        system: String = "system",
        task: String = "task",
        options: GenerationOptions = GenerationOptions()
    ): String {
        val messages = listOf(
            ChatMessage(ChatRole.SYSTEM, system),
            ChatMessage(ChatRole.USER, task)
        )

        return cache
            .generate(messages = messages, options = options)
            .toList()
            .joinToString("")
    }

    private companion object {
        const val MODEL = "a model"
    }
}
