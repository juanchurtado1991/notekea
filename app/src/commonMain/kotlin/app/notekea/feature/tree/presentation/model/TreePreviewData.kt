package app.notekea.feature.tree.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NaturalNameComparator
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.feature.tree.domain.tree.FlattenTreeUseCase
import app.notekea.feature.tree.domain.tree.TreePreferences
import app.notekea.feature.tree.domain.tree.TreeSort
import kotlin.time.Instant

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

        tree.withNote(NoteEntry(file, metadata))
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
}
