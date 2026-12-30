package app.notekea.suggestions.eval

import app.notekea.chat.eval.EvalModels
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.suggestions.domain.FolderChoice
import app.notekea.search.eval.EvalVault
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/**
 * Notes given a folder by the model: each note of the nine dev vaults in a folder is asked as if at the root, the other
 * notes showing the folders; precision is how often the folder said is its own. See [REPORT].
 */
class FolderChoiceEvalChatModelTest {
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
    fun `the model gives a note its own folder or none`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))
        val choice = FolderChoice(engine)
        val said = mutableListOf<Pair<String, Boolean?>>()

        VAULTS.forEach { vault ->
            val texts = EvalVault.committed(vault)

            // A daily note is never asked for, its folder kept by its date's name.
            texts
                .keys
                .filter {
                    it.parent?.isRoot == false && !DAY.matches(it.nameWithoutExtension)
                }.forEach { note ->
                    val others = texts.keys.filter {
                        it != note && it.parent?.isRoot == false
                    }

                    val folders = others
                        .groupBy {
                            it.parent!!
                        }.mapValues { (_, notes) ->
                            notes.map { it.nameWithoutExtension }
                        }

                    val chosen = choice.of(
                        note.nameWithoutExtension,
                        texts.getValue(note),
                        folders
                    )

                    said += "$vault: ${note.value} → ${chosen?.value ?: "none"}" to chosen?.let {
                        it == note.parent
                    }
                }
        }

        val spoken = said.mapNotNull { it.second }
        val right = spoken.count { it }

        val report = "Model ${size.id}: right $right of ${spoken.size} said (${percent(right, spoken.size)} %), " +
            "said for ${spoken.size} of ${said.size} notes (${percent(spoken.size, said.size)} %)\n\n" +
            said.filter { it.second == false }.joinToString("\n") { it.first }

        File(REPORT).run {
            parentFile.mkdirs()
            writeText(report + "\n")
        }

        println(report)
    }

    private fun percent(part: Int, whole: Int): Int = if (whole == 0) 0 else part * 100 / whole

    private companion object {
        const val REPORT = "build/reports/folder-choice-eval.txt"
        val DAY = Regex("\\d{4}-\\d{2}-\\d{2}.*")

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
