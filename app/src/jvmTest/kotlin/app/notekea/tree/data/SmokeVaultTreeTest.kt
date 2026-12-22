package app.notekea.tree.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.tree.domain.FakeFileWatcher
import app.notekea.tree.domain.FakeNoteMetadataCache
import app.notekea.tree.domain.ObserveVaultTreeUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runs the production scanner and frontmatter reader on the `Personal Notes` smoke vault, so the tree the smoke test
 * shows is the one these adapters build from real files (hidden folders, a `.txt` file, accents, mixed frontmatter).
 */
class SmokeVaultTreeTest {
    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun `the personal notes vault lists its twelve notes with their frontmatter`() = runTest(
        testDispatcher
    ) {
        val tree = loadTree()

        assertEquals(12, tree.notes.size)

        assertEquals(
            listOf(
                listOf("recipe", "venezuelan"),
                listOf("travel"),
                listOf("ideas", "notekea"),
                emptyList()
            ),
            listOf(AREPAS, LISBON, ROADMAP_THOUGHTS, CAFE).map {
                tree.notes
                    .getValue(RelativePath(it))
                    .metadata.tags
            }
        )

        assertEquals(
            emptyList(),
            tree.folders.filter { folder ->
                folder
                    .value
                    .split(RelativePath.SEPARATOR)
                    .any { it.startsWith(".") }
            }
        )
    }

    private suspend fun loadTree(): VaultTree {
        val dispatchers = FakeAppDispatchers(testDispatcher)

        val observeVaultTree = ObserveVaultTreeUseCase(
            OkioNoteScanner(
                FileSystem.SYSTEM,
                dispatchers
            ),
            OkioNoteMetadataReader(
                FileSystem.SYSTEM,
                dispatchers
            ),
            FakeFileWatcher(),
            FakeNoteMetadataCache()
        )

        val outcome = observeVaultTree(
            (VAULTS_DIRECTORY.toPath() / PERSONAL).toString()
        ).first()

        return (outcome as Outcome.Success).value
    }

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val CAFE = "Recipes/Café con leche.md"
        private const val LISBON = "Travel/Lisbon trip.md"
        private const val PERSONAL = "Personal Notes"
        private const val ROADMAP_THOUGHTS = "Ideas/Notekea roadmap thoughts.md"
        private const val VAULTS_DIRECTORY = "../smoke-data/vaults"
    }
}
