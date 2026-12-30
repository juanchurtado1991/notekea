package app.notekea.chat.eval

import app.notekea.core.common.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.clips.data.DuckDuckGoSearch
import app.notekea.feature.clips.data.HtmlArticleExtractor
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.section.ClipSectionUseCase
import app.notekea.feature.clips.domain.section.DescribeSectionUseCase
import app.notekea.feature.clips.domain.section.FindSectionUseCase
import app.notekea.feature.clips.domain.section.SectionRanker
import app.notekea.feature.clips.domain.section.SupportCheck
import app.notekea.search.eval.EvalVault
import app.notekea.shell.data.chat.ClipsForChat
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/**
 * A person played by hand: the chat's loop on `Agent Eval`, with the memory and the web, takes one message at a time
 * from `in-<n>.txt` in `-ProlePlay` and writes its turn to `out-<n>.md`, the conversation kept as the chat keeps it.
 * `STOP` ends it. Changes are proposed and never made, as in the evaluations.
 */
class RolePlayChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.LARGE
    private val talk = File(System.getProperty("notekea.roleplay").orEmpty())
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()

    private val embedder = LlamaTextEmbedder(
        System.getProperty("notekea.embedding.model").orEmpty(),
        natives
    )

    private val setup = ModelSetup(
        size,
        folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        folder.resolve("bge-reranker-v2-m3-Q4_K_M.gguf").toString(),
        1,
        ModelSetup.CONTEXT_TOKENS,
        true
    )

    private val engine = LlamaLlmEngine(
        { Outcome.Success(setup) },
        natives,
        dispatchers
    )

    private val pages = RecordedPageFetcher(
        LivePages(dispatchers),
        File(
            System
                .getProperty("notekea.web.pages")
                .orEmpty()
                .ifEmpty { "build/web-pages" }
        )
    )

    private val extractor = HtmlArticleExtractor()

    private val clip = ClipWebPageUseCase(
        pages,
        extractor,
        engine,
        SupportCheck(engine)
    )

    private val clips = ClipsForChat(
        clip,
        FindSectionUseCase(
            pages,
            SectionRanker(embedder)
        ),
        ClipSectionUseCase(clip),
        DescribeSectionUseCase(engine),
        pages,
        extractor,
        JvmLocalCalendar(),
        Clock.System
    )

    @AfterTest
    fun tearDown() {
        engine.close()
        embedder.close()
    }

    @Test
    fun `a person talks with the chat one message at a time`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)) && talk.isDirectory)

        val indexed = EvalVault.of(
            AgentWideCases.VAULT,
            embedder,
            dispatchers
        )

        val notes = AgentEvalSetup.withWritten(
            indexed,
            AgentEvalSetup.withMetadata(indexed, dispatchers),
            mapOf(VaultGuide.MEMORY.value to WebEvalCases.COSTA_RICA)
        )

        val cache = NoteTextCache(indexed.store)
        val runner = AgentEvalSetup.runnerOf(indexed, cache, engine)
        val search = DuckDuckGoSearch(RecordedResults(pages)::at)
        val loop = LoopEval.loopOf(engine, embedder, indexed, runner, clips, search, clips)
        val history = mutableListOf<ChatExchange>()

        var number = 1

        while (true) {
            val asked = messageOf(number) ?: break
            if (asked.trim() == STOP) break

            val context = AgentEvalSetup
                .contextOf(notes = notes)
                .copy(history = history.toList())

            val steps = loop(TurnTask(asked), indexed.path, notes, context, null).toList()

            File(talk, "out-$number.md").writeText(steps.joinToString("\n") { "- $it" })

            history += ChatExchange(
                asked,
                replyOf(steps.last())
            )

            number++
        }
    }

    // The person's next message, waited for until it is written; null when none comes in the time allowed.
    private suspend fun messageOf(number: Int): String? {
        val file = File(talk, "in-$number.txt")

        repeat(WAITS) {
            if (file.isFile) return file.readText()
            delay(WAIT)
        }

        return null
    }

    // What the conversation keeps of a turn, as the chat's history does.
    private fun replyOf(end: AgentStep): String = when (end) {
        is AgentStep.Finished -> end.summary
        is AgentStep.Asked -> "${end.question} ${end.options.joinToString(" / ")}"
        is AgentStep.Proposed -> end.summary
        is AgentStep.SourcesFound -> "Found sources: ${end.sources.joinToString { it.result.url }}"
        else -> end.toString()
    }

    private companion object {
        const val STOP = "STOP"
        const val WAITS = 720
        val WAIT = 5.seconds
    }
}
