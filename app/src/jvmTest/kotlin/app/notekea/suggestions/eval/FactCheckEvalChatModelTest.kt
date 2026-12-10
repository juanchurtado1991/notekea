package app.notekea.suggestions.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.chat.eval.EvalModels
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.search.eval.EvalVault
import app.notekea.suggestions.domain.FactCheck
import app.notekea.suggestions.domain.FactLines
import app.notekea.suggestions.domain.VaultLook
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Facts that contradict each other (PR D): each line of the nine dev vaults that tells a number of a note it links is
 * asked as written (it should agree) and with one number changed (it should not). The report goes to [REPORT].
 */
class FactCheckEvalChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size =
        ModelSize.fromId(id = System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD

    private val setup = ModelSetup(
        size = size,
        modelPath = folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        rerankerPath = folder.resolve(EvalModels.RERANKER_FILE).toString(),
        slots = 1,
        contextTokens = ModelSetup.CONTEXT_TOKENS,
        onGpu = true
    )

    private val engine = LlamaLlmEngine(
        setupSource = { Outcome.Success(value = setup) },
        nativeFolder = Files.createTempDirectory("notekea-natives").toString(),
        dispatchers = JvmAppDispatchers()
    )

    @AfterTest
    fun tearDown() = engine.close()

    @Test
    fun `a line that agrees is left alone and a changed number is told`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))
        val check = FactCheck(llmEngine = engine)
        val asWritten = mutableListOf<String>()
        val changed = mutableListOf<String>()
        var lines = 0
        var changes = 0

        VAULTS.forEach { vault ->
            val texts = EvalVault.committed(vault = vault)

            val facts = FactLines(linkFinder = JetBrainsMarkdownLinkFinder())
                .of(look = lookOf(texts = texts))

            facts.forEach { fact ->
                lines++
                val title = fact.target.nameWithoutExtension

                val agrees = check.contradicts(
                    line = fact.line,
                    title = title,
                    excerpt = fact.excerpt
                )

                if (agrees) asWritten += "$vault: ${fact.line}"
                // A changed number contradicts only when the other note says the one it had.
                val (number, other) = changedNumber(line = fact.line) ?: return@forEach
                if (number !in fact.excerpt) return@forEach
                changes++
                val isTold = check.contradicts(line = other, title = title, excerpt = fact.excerpt)
                if (!isTold) changed += "$vault: $other"
            }
        }

        val report =
            "Model ${size.id}, $lines lines: said to contradict as written ${asWritten.size} " +
                "(${percent(asWritten.size, lines)} %); of $changes numbers changed that the other note " +
                "says, missed ${changed.size} (told ${percent(changes - changed.size, changes)} %)\n\n" +
                "As written, said to contradict:\n" + asWritten.joinToString(separator = "\n") +
                "\n\nChanged, missed:\n" + changed.joinToString(separator = "\n")

        File(REPORT).run {
            parentFile.mkdirs()
            writeText(text = report + "\n")
        }

        println(report)
    }

    private fun lookOf(
        texts: Map<app.notekea.core.notes.domain.RelativePath, String>
    ): VaultLook = VaultLook(
        notes = texts.keys.map {
            NoteEntry(
                file = NoteFile(path = it, size = null, modifiedAt = null),
                metadata = NoteMetadata.NONE
            )
        },
        texts = texts.mapValues {
            NoteText(
                body = it.value,
                folded = it.value.lowercase()
            )
        },
        attachments = emptyList(),
        today = CalendarDate(year = 2026, month = 12, day = 6),
        daily = DailyNoteSettings.DEFAULT,
        templatesFolder = null
    )

    // The line with its first number out of a link changed, as a note that says it differently would.
    private fun changedNumber(line: String): Pair<String, String>? {
        val outside = line.replace(regex = LINK) { "\u0000".repeat(n = it.value.length) }
        val number = NUMBER.find(input = outside) ?: return null
        val value = number.value.toLongOrNull() ?: return null
        val other = if (value < 10) value + 3 else value + value / 3 + 1

        return number.value to line.replaceRange(
            range = number.range,
            replacement = other.toString()
        )
    }

    private fun percent(part: Int, whole: Int): Int = if (whole == 0) 0 else part * 100 / whole

    private companion object {
        const val REPORT = "build/reports/fact-check-eval.txt"
        val LINK = Regex(pattern = "\\[\\[[^\\]]*]]")
        val NUMBER = Regex(pattern = "\\d+")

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
