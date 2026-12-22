package app.notekea.tree.domain

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SharedFileWatcherTest {
    private val changes = MutableSharedFlow<VaultChange>()

    // The tree and sync each watched every folder of the vault.
    @Test
    fun `the tree and sync hear a change through one watcher`() = runTest {
        val shared = SharedFileWatcher(
            object : FileWatcher {
                override fun watch(vaultPath: String): Flow<VaultChange> = changes
            }
        )

        val heard = mutableListOf<String>()
        backgroundScope.launch { shared.changesIn(VAULT).collect { heard += SYNC } }
        backgroundScope.launch { shared.changesIn("/another").collect { heard += "another" } }
        backgroundScope.launch { shared.watch(VAULT).collect { heard += TREE } }
        runCurrent()
        val watchers = changes.subscriptionCount.value

        changes.emit(VaultChange.Modified(RelativePath("Plan.md")))
        runCurrent()

        assertEquals(1 to setOf(SYNC, TREE), watchers to heard.toSet())
    }

    private companion object {
        const val SYNC = "sync"
        const val TREE = "tree"
    }
}
