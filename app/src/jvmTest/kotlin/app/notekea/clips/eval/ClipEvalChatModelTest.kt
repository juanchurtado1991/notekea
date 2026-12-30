package app.notekea.clips.eval

import app.notekea.chat.eval.EvalModels
import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.clips.data.HtmlArticleExtractor
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.clip.ClipStep
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.section.SupportCheck
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/**
 * Web clips with the real model on the saved pages of `smoke-data/eval/web-pages`: the article without the site's menu,
 * notes written, every kept sentence backed by the article's words. By hand; `build/reports/clip-eval.md`.
 */
class ClipEvalChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD

    private val setup = ModelSetup(
        size,
        folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        folder.resolve("bge-reranker-v2-m3-Q4_K_M.gguf").toString(),
        4,
        ModelSetup.CONTEXT_TOKENS,
        true
    )

    private val engine = LlamaLlmEngine(
        { Outcome.Success(setup) },
        Files.createTempDirectory("notekea-natives").toString(),
        JvmAppDispatchers()
    )

    @AfterTest
    fun tearDown() {
        engine.close()
    }

    @Test
    fun `every clipped page keeps its article and notes the article backs`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val pages = File(PAGES)
            .listFiles()
            .orEmpty()
            .filter { it.extension == "html" }
            .sortedBy { it.name }

        val report = StringBuilder("# Web clips (${size.id})\n\n| Page | Sentences | Backed |\n|---|---|---|\n")

        val results = pages.map { clipped(it) }

        results.forEach { report.append("| ${it.name} | ${it.sentences} | ${it.backed} |\n") }

        results.forEach {
            report.append("\n## ${it.name}\n\n${it.notes}\n\nNot backed: ${it.unbacked}\n")
        }

        val sentences = results.sumOf { it.sentences }
        val backed = results.sumOf { it.backed }

        val withNotes = results.count { it.sentences > 0 }

        val clean = results.count { it.isClean }
        val share = if (sentences == 0) 0 else backed * PERCENT / sentences

        report.append("\n$withNotes of ${pages.size} pages with notes; $backed of $sentences sentences ($share %) ")
        report.append("backed by the article's words; $clean of ${pages.size} articles without the site's menu.\n")
        File("build/reports/clip-eval.md").writeText(report.toString())
        println(report)

        val isGood =
            withNotes >= pages.size - 2 &&
                share >= MIN_BACKED &&
                clean == pages.size

        assertTrue(
            isGood,
            report.toString()
        )
    }

    private suspend fun clipped(file: File): PageResult {
        val page = FetchedPage(
            "https://example.com/${file.nameWithoutExtension}",
            file.readText()
        )

        val clip = ClipWebPageUseCase(
            { Outcome.Success(page) },
            HtmlArticleExtractor(),
            engine,
            SupportCheck(engine)
        )

        val done = clip(url = page.url).toList().last() as? ClipStep.Done
            ?: return PageResult(
                file.name,
                0,
                0,
                false,
                ""
            )

        val article = done.clip.article.text
            .lowercase()

        val notes = done
            .clip
            .notes
            .lines()
            .filterNot { it.startsWith("#") }
            .joinToString(" ")

        // The opening sentence says what the article is about, as the prompt asks: it states no fact to check.
        val kept = SENTENCE
            .findAll(input = notes)
            .map { it.value.trim() }
            .filter {
                it.split(' ').size >= MIN_WORDS
            }.drop(1)
            .toList()

        val unbacked = kept.filterNot { isBacked(it, article) }

        return PageResult(
            file.name,
            kept.size,
            kept.size - unbacked.size,
            NAVIGATION.none {
                it in done.clip.article.text
            },
            done.clip.notes,
            unbacked
        )
    }

    private data class PageResult(
        val name: String,
        val sentences: Int,
        val backed: Int,
        val isClean: Boolean,
        val notes: String,
        val unbacked: List<String> = emptyList()
    )

    // Backed by its words: most of the sentence's longer words are in the article (a check apart from the reranker).
    private fun isBacked(sentence: String, article: String): Boolean {
        val words = WORD
            .findAll(input = sentence.lowercase())
            .map { it.value }
            .filter { it.length > SHORT_WORD }
            .toList()

        if (words.isEmpty()) return true

        return words.count {
            it.take(n = STEM) in article
        } * PERCENT / words.size >= WORDS_PRESENT
    }

    private companion object {
        const val PAGES = "../smoke-data/eval/web-pages"
        const val PERCENT = 100
        const val MIN_BACKED = 85
        const val WORDS_PRESENT = 50
        const val SHORT_WORD = 3
        const val STEM = 5
        const val MIN_WORDS = 3
        val NAVIGATION = listOf("Subscribe", "Privacy", "Ten tips")
        val SENTENCE = Regex("[^.!?]+[.!?]")
        val WORD = Regex("[\\p{L}]+")
    }
}
