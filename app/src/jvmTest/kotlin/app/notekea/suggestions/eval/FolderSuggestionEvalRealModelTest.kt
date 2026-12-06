package app.notekea.suggestions.eval

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.search.eval.EvalVault
import app.notekea.suggestions.domain.FolderVote
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Notes given a folder (PR D, `docs/suggestions.md`): each note of the nine dev vaults that is in a folder is taken as
 * if it were at the root, and the folder its links and closest notes vote for is compared with its own. Precision is
 * how often a folder said is right (a wrong one is worse than none), coverage how often one is said; a few rules of
 * how many must agree are measured side by side. The report goes to [REPORT].
 */
class FolderSuggestionEvalRealModelTest {
    private val dispatchers = JvmAppDispatchers()
    private val embedder = LlamaTextEmbedder(
        modelPath = System.getProperty(MODEL_PROPERTY),
        nativeFolder = Files.createTempDirectory("notekea-natives").toString()
    )

    @AfterTest
    fun closeEmbedder() = embedder.close()

    @Test
    fun `folders are said right or not at all`() = runBlocking {
        val votes = RULES.associateWith { mutableListOf<Boolean?>() }

        VAULTS.forEach { vault -> measure(vault = vault, votes = votes) }

        val lines = votes.map { (rule, said) ->
            val spoken = said.filterNotNull()
            val right = spoken.count { it }

            "voters ${rule.first}, least ${rule.second}, share ${rule.third}/10: " +
                "right $right of ${spoken.size} said (${percent(right, spoken.size)} %), " +
                "said for ${spoken.size} of ${said.size} notes (${percent(spoken.size, said.size)} %)"
        }

        File(REPORT).run {
            parentFile.mkdirs()
            writeText(text = lines.joinToString(separator = "\n") + "\n")
        }

        println(lines.joinToString(separator = "\n"))
    }

    private suspend fun measure(
        vault: String,
        votes: Map<Triple<Int, Int, Int>, MutableList<Boolean?>>
    ) {
        val indexed = EvalVault.of(vault = vault, embedder = embedder, dispatchers = dispatchers)
        val paths = indexed.notes.map { it.file.path }

        val related = FindRelatedNotesUseCase(
            chunkNote = ChunkNoteUseCase(noteSections = NoteSections(outlineFinder = OutlineFinder())),
            textEmbedder = embedder,
            vectorIndex = indexed.index,
            noteContentStore = indexed.store,
            linkFinder = JetBrainsMarkdownLinkFinder()
        )

        paths.filter { it.parent?.isRoot == false }.forEach { note ->
            val text = indexed.store.texts.getValue(note)
            val found = related(vaultPath = indexed.path, note = note, text = text, notes = paths)
            val notes = (found as? Outcome.Success)?.value ?: return@forEach

            votes.forEach { (rule, said) ->
                val vote = FolderVote(voters = rule.first, least = rule.second, share = rule.third)

                val folder = vote.of(
                    related = notes,
                    isLeftOut = { false }
                )

                said += folder?.let { it == note.parent }
            }
        }
    }

    private fun percent(part: Int, whole: Int): Int = if (whole == 0) 0 else part * 100 / whole

    private companion object {
        const val MODEL_PROPERTY = "notekea.embedding.model"
        const val REPORT = "build/reports/folder-suggestion-eval.txt"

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

        val RULES = listOf(
            Triple(5, 3, 6),
            Triple(5, 4, 7),
            Triple(5, 3, 8),
            Triple(8, 4, 6),
            Triple(8, 5, 7),
            Triple(3, 2, 7)
        )
    }
}
