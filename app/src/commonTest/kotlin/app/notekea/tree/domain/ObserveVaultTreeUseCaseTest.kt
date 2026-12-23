package app.notekea.tree.domain

import app.cash.turbine.test
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveVaultTreeUseCaseTest {
    private val scanner = FakeNoteScanner()
    private val reader = FakeNoteMetadataReader()
    private val watcher = FakeFileWatcher()
    private val cache = FakeNoteMetadataCache()
    private val observeVaultTree = ObserveVaultTreeUseCase(
        scanner,
        reader,
        watcher,
        cache
    )

    @Test
    fun `the first tree has every note with its frontmatter`() = runTest {
        scanner.addNote(file(AREPAS))
        scanner.folders += RelativePath(RECIPES)
        reader.metadata[RelativePath(AREPAS)] = tags("recipe")

        observeVaultTree(vaultPath = VAULT).test {
            assertEquals(
                success(
                    VaultTree(
                        setOf(RelativePath(RECIPES)),
                        mapOf(
                            RelativePath(value = AREPAS) to entry(
                                AREPAS,
                                metadata = tags("recipe")
                            )
                        )
                    )
                ),
                awaitItem()
            )
        }
    }

    @Test
    fun `a note that cannot be read is listed without metadata`() = runTest {
        scanner.addNote(file(AREPAS))
        reader.metadata[RelativePath(AREPAS)] = null

        observeVaultTree(vaultPath = VAULT).test {
            assertEquals(
                NoteMetadata.NONE,
                (awaitItem() as Outcome.Success)
                    .value
                    .notes
                    .getValue(RelativePath(AREPAS))
                    .metadata
            )
        }
    }

    @Test
    fun `a failing scan reports the error and ends`() = runTest {
        scanner.failure = NotesError.VaultMissing(VAULT)

        observeVaultTree(vaultPath = VAULT).test {
            assertEquals(
                Outcome.Failure(NotesError.VaultMissing(VAULT)),
                awaitItem()
            )

            awaitComplete()
        }
    }

    // The code review of 2026-11-13: where the disk tells no case apart, the old name still answers after a rename
    // that only changes case, and stayed in the tree beside the new one.
    @Test
    fun `a rename that only changes case leaves the new name alone, even when the old one still answers`() =
        runTest { assertRenamed(AREPAS, AREPAS.lowercase()) }

    @Test
    fun `a rename that only joins an accent leaves the new name alone, even when the old one still answers`() =
        runTest { assertRenamed("Cafe\u0301.md", "Caf\u00E9.md") }

    private suspend fun assertRenamed(name: String, renamed: String) {
        scanner.addNote(file(name))

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()
            scanner.addNote(file(renamed))
            watcher.emit(VaultChange.Deleted(RelativePath(name)))

            watcher.emit(
                VaultChange.Created(
                    RelativePath(renamed),
                    false
                )
            )

            assertEquals(
                setOf(RelativePath(renamed)),
                (awaitItem() as Outcome.Success).value.notes.keys
            )

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `changes that arrive together are applied in one update`() = runTest {
        scanner.addNote(file(AREPAS))
        scanner.addNote(file(LISBON))

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()
            scanner.files.remove(RelativePath(LISBON))

            scanner.addNote(
                file(AREPAS, 1L)
            )

            scanner.addNote(file(NEW_NOTE))
            watcher.emit(VaultChange.Deleted(RelativePath(LISBON)))
            watcher.emit(VaultChange.Modified(RelativePath(AREPAS)))

            watcher.emit(
                VaultChange.Created(
                    RelativePath(NEW_NOTE),
                    false
                )
            )

            assertEquals(
                setOf(RelativePath(AREPAS), RelativePath(NEW_NOTE)),
                (awaitItem() as Outcome.Success).value.notes.keys
            )

            assertEquals(
                file(AREPAS, 1L),
                scanner.files.getValue(RelativePath(AREPAS))
            )

            expectNoEvents()
        }
    }

    @Test
    fun `files that are not notes are listed, and added and removed as they change`() = runTest {
        scanner.addNote(file(AREPAS))
        scanner.addAttachment(file(PLATE))

        observeVaultTree(vaultPath = VAULT).test {
            val first = (awaitItem() as Outcome.Success).value
            scanner.attachments.remove(RelativePath(PLATE))
            scanner.addAttachment(file(MENU))
            watcher.emit(VaultChange.Deleted(RelativePath(PLATE)))

            watcher.emit(
                VaultChange.Created(RelativePath(MENU), false)
            )

            assertEquals(
                listOf(
                    setOf(RelativePath(PLATE)),
                    setOf(RelativePath(MENU))
                ),
                listOf(
                    first.attachments.keys,
                    (awaitItem() as Outcome.Success).value.attachments.keys
                )
            )

            assertEquals(setOf(RelativePath(AREPAS)), first.notes.keys)
        }
    }

    @Test
    fun `a deleted folder takes its notes with it`() = runTest {
        scanner.addNote(file(AREPAS))
        scanner.folders += RelativePath(RECIPES)

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()
            scanner.files.clear()
            watcher.emit(VaultChange.Deleted(RelativePath(RECIPES)))
            assertEquals(success(VaultTree.EMPTY), awaitItem())
        }
    }

    @Test
    fun `a new folder or lost events rescan, reading only notes that changed`() = runTest {
        scanner.addNote(file(AREPAS))
        scanner.addNote(file(LISBON))

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()
            reader.reads.clear()

            scanner.addNote(
                file(LISBON, 1L)
            )

            scanner.addNote(file("Moved in/Packing checklist.md"))
            scanner.folders += RelativePath("Moved in")

            watcher.emit(
                VaultChange.Created(
                    RelativePath("Moved in"),
                    true
                )
            )

            awaitItem()
            watcher.emit(VaultChange.Overflow)
            awaitItem()

            assertEquals(
                listOf(
                    RelativePath("Moved in/Packing checklist.md"),
                    RelativePath(LISBON)
                ),
                reader.reads.sortedBy { it.value }
            )

            assertEquals(3, scanner.scanCount)
        }
    }

    @Test
    fun `a note without size or date is always read again on a rescan`() = runTest {
        scanner.addNote(
            file(AREPAS, size = null)
        )

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()
            watcher.emit(VaultChange.Overflow)
            awaitItem()

            assertEquals(
                listOf(RelativePath(AREPAS), RelativePath(AREPAS)),
                reader.reads
            )
        }
    }

    @Test
    fun `a rescan that fails reports the error and ends`() = runTest {
        scanner.addNote(file(AREPAS))

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()
            scanner.failure = NotesError.PermissionDenied(VAULT)
            watcher.emit(VaultChange.Overflow)

            assertEquals(
                Outcome.Failure(NotesError.PermissionDenied(VAULT)),
                awaitItem()
            )

            awaitComplete()
        }
    }

    @Test
    fun `the cached tree shows first and only notes that changed are read again`() = runTest {
        cache.entries[RelativePath(AREPAS)] = entry(
            AREPAS,
            metadata = tags("recipe")
        )

        cache.entries[RelativePath(LISBON)] = entry(LISBON)
        scanner.addNote(file(AREPAS))

        scanner.addNote(
            file(LISBON, 1L)
        )

        observeVaultTree(vaultPath = VAULT).test {
            val cached = (awaitItem() as Outcome.Success).value
            val scanned = (awaitItem() as Outcome.Success).value

            assertEquals(listOf(RelativePath(LISBON)), reader.reads)

            val arepas = scanned.notes.getValue(RelativePath(AREPAS))
            val lisbon = scanned.notes.getValue(RelativePath(LISBON))

            assertEquals(
                tags("recipe") to file(LISBON, 1L),
                arepas.metadata to lisbon.file
            )

            assertEquals(
                setOf(RelativePath("Recipes"), RelativePath("Travel")),
                cached.folders
            )

            // Only the cached tree says so: it may still list files deleted while Notekea was closed.
            assertEquals(
                true to false,
                cached.isFromCache to scanned.isFromCache
            )
        }
    }

    @Test
    fun `only what changed is saved to the cache`() = runTest {
        scanner.addNote(file(AREPAS))
        scanner.addNote(file(LISBON))

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()
            scanner.files.remove(RelativePath(LISBON))
            watcher.emit(VaultChange.Deleted(RelativePath(LISBON)))
            awaitItem()

            assertEquals(
                listOf(
                    listOf(RelativePath(AREPAS), RelativePath(LISBON)) to
                        emptyList(),
                    emptyList<RelativePath>() to listOf(RelativePath(LISBON))
                ),
                cache.updates.map { (upserted, removed) ->
                    upserted.sortedBy { it.value } to removed
                }
            )
        }
    }

    @Test
    fun `a note that cannot be read is cached without its size, so it is read again next time`() = runTest {
        scanner.addNote(file(AREPAS))
        reader.metadata[RelativePath(AREPAS)] = null

        observeVaultTree(vaultPath = VAULT).test {
            awaitItem()

            assertEquals(
                null,
                cache.entries
                    .getValue(RelativePath(AREPAS))
                    .file.size
            )
        }
    }

    private fun success(tree: VaultTree): Outcome<VaultTree, NotesError> = Outcome.Success(
        tree
    )

    companion object {
        private const val MENU = "Recipes/attachments/menu.pdf"
        private const val PLATE = "Recipes/attachments/plate.png"
        private const val AREPAS = "Recipes/Arepas.md"
        private const val LISBON = "Travel/Lisbon trip.md"
        private const val NEW_NOTE = "New note.md"
        private const val RECIPES = "Recipes"
    }
}
