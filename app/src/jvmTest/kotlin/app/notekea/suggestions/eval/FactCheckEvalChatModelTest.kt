package app.notekea.suggestions.eval

import app.notekea.chat.eval.EvalModels
import app.notekea.core.common.Outcome
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.text.NoteText
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.suggestions.domain.VaultLook
import app.notekea.feature.suggestions.domain.facts.FactCheck
import app.notekea.feature.suggestions.domain.facts.FactLines
import app.notekea.search.eval.EvalVault
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/**
 * Facts that contradict each other: each line of the nine dev vaults that tells a number of a note it links is asked as
 * written (it should agree) and with one number changed (it should not). The report goes to [REPORT].
 */
class FactCheckEvalChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD

    private val setup = ModelSetup(
        size,
        folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        folder.resolve(EvalModels.RERANKER_FILE).toString(),
        1,
        ModelSetup.CONTEXT_TOKENS,
        true
    )

    private val engine = LlamaLlmEngine(
        { Outcome.Success(setup) },
        Files.createTempDirectory("notekea-natives").toString(),
        JvmAppDispatchers()
    )

    @AfterTest
    fun tearDown() = engine.close()

    @Test
    fun `a line that agrees is left alone and a changed number is told`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))
        val check = FactCheck(engine)
        val asWritten = mutableListOf<String>()
        val changed = mutableListOf<String>()
        var lines = 0
        var changes = 0

        VAULTS.forEach { vault ->
            val texts = EvalVault.committed(vault)

            val facts = FactLines(linkFinder = JetBrainsMarkdownLinkFinder())
                .of(lookOf(texts))

            facts.forEach { fact ->
                lines++
                val title = fact.target.nameWithoutExtension

                val agrees = check.contradicts(
                    fact.line,
                    title,
                    fact.excerpt
                )

                if (agrees) asWritten += "$vault: ${fact.line}"
                // A changed number contradicts only when the other note says the one it had.
                val (number, other) = changedNumber(fact.line) ?: return@forEach
                if (number !in fact.excerpt) return@forEach
                changes++
                val isTold = check.contradicts(other, title, fact.excerpt)
                if (!isTold) changed += "$vault: $other"
            }
        }

        val report = "Model ${size.id}, $lines lines: said to contradict as written ${asWritten.size} " +
            "(${percent(asWritten.size, lines)} %); of $changes numbers changed that the other note " +
            "says, missed ${changed.size} (told ${percent(changes - changed.size, changes)} %)\n\n" +
            "As written, said to contradict:\n" + asWritten.joinToString("\n") +
            "\n\nChanged, missed:\n" + changed.joinToString("\n")

        File(REPORT).run {
            parentFile.mkdirs()
            writeText(report + "\n")
        }

        println(report)
    }

    private fun lookOf(
        texts: Map<app.notekea.core.common.files.RelativePath, String>
    ): VaultLook = VaultLook(
        texts.keys.map {
            NoteEntry(
                NoteFile(it, null, null),
                NoteMetadata.NONE
            )
        },
        texts.mapValues {
            NoteText(
                it.value,
                it.value.lowercase()
            )
        },
        emptyList(),
        CalendarDate(2026, 12, 6),
        DailyNoteSettings.DEFAULT,
        null
    )

    // The line with its first number out of a link changed, as a note that says it differently would.
    private fun changedNumber(line: String): Pair<String, String>? {
        val outside = line.replace(LINK) { "\u0000".repeat(it.value.length) }
        val number = NUMBER.find(outside) ?: return null
        val value = number.value.toLongOrNull() ?: return null
        val other = if (value < 10) value + 3 else value + value / 3 + 1

        return number.value to line.replaceRange(
            number.range,
            other.toString()
        )
    }

    private fun percent(part: Int, whole: Int): Int = if (whole == 0) 0 else part * 100 / whole

    private companion object {
        const val REPORT = "build/reports/fact-check-eval.txt"
        val LINK = Regex("\\[\\[[^\\]]*]]")
        val NUMBER = Regex("\\d+")

        val VAULTS = listOf(
            "Blind Familia",
            "Blind Freelance Writer",
            "Blind Grad Student",
            "Blind Health Log",
            "Blind Hobbies",
            "Blind Household",
            "Blind Inmuebles",
            "Blind Restaurante",
            "Blind Tech Lead"
        )
    }
}
