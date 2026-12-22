package app.notekea.tree.presentation.model

import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.tree.domain.FlattenTreeUseCase
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreeSort
import kotlin.time.Instant

/** A believable vault for the sidebar previews. */
internal object TreePreviewData {
    const val VAULT_NAME = "Personal Notes"
    const val VAULT_PATH = "/home/ana/Notes"
    private const val MODIFIED_MILLIS = 1_800_000_000_000L
    private const val SIZE = 512L
    private val GARDEN = RelativePath("Projects/Garden")
    private val PROJECTS = RelativePath("Projects")
    private val TOMATO_PLAN = RelativePath("Projects/Garden/Tomato plan.md")
    private val PATHS = listOf(
        "Welcome.md",
        "Ideas/Reading list.md",
        "Journal/2026-10-20.md",
        "Journal/2026-10-21.md",
        "Projects/Garden/Tomato plan.md",
        "Recipes/Arepas.md",
        "Recipes/Café con leche.md",
        "Travel/Lisbon trip.md"
    )
    private val TOMATO_METADATA = NoteMetadata(
        listOf("garden", "plans"),
        listOf("Tomatoes"),
        "Tomato plan 2026"
    )

    val tree: VaultTree = PATHS.fold(VaultTree.EMPTY) { tree, path ->
        val file = NoteFile(
            RelativePath(path),
            SIZE,
            Instant.fromEpochMilliseconds(MODIFIED_MILLIS)
        )

        val metadata = if (file.path == TOMATO_PLAN) {
            TOMATO_METADATA
        } else {
            NoteMetadata.NONE
        }

        tree.withNote(
            NoteEntry(file, metadata)
        )
    }

    fun state(
        expanded: Set<RelativePath> = setOf(PROJECTS, GARDEN),
        selected: RelativePath? = TOMATO_PLAN
    ): VaultTreeState = VaultTreeState(
        VAULT_PATH,
        PreviewPlatformConventions.linux,
        false,
        tree,
        FlattenTreeUseCase(naturalNameComparator = NaturalNameComparator())(
            tree,
            expanded,
            TreeSort.NAME
        ),
        TreePreferences(expanded, TreeSort.NAME),
        selectedPath = selected
    )

    fun sidebarHiddenState(): VaultTreeState = state().withPreferences { it.copy(isSidebarCollapsed = true) }

    fun renamingState(): VaultTreeState = state().copy(
        renaming = RenameDraft(TOMATO_PLAN, "Tomato plan 2027")
    )
}
