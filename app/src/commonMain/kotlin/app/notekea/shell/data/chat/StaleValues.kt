package app.notekea.shell.data.chat

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.writing.OverwrittenValues

/** A property changed since its card was made: looked for before the plan's first step, and as each value is written. */
internal class StaleValues(private val noteContentStore: NoteContentStore) {
    private val frontmatterReader = FrontmatterReader()

    suspend fun problemOf(vaultPath: String, steps: List<ActionStep>): ActionProblem? = steps
        .withIndex()
        .filter { (_, step) -> step.kind == ActionKind.SET_PROPERTY }
        .firstNotNullOfOrNull { (index, step) ->
            val earlier = steps.take(index)

            step.notes
                .firstOrNull { isStaleOnDisk(vaultPath, step, it, earlier) }
                ?.let { PlanPaths.originOf(it, earlier).path }
                ?.let { ActionProblem.PropertyChanged(it.nameWithoutExtension, step.property.orEmpty()) }
        }

    // A name the plan changed before may have changed the links in the value.
    fun isStale(
        text: String,
        step: ActionStep,
        path: RelativePath,
        earlier: List<ActionStep>
    ): Boolean = earlier.all { it.moves.isEmpty() } && isChanged(text, step, path, earlier)

    private suspend fun isStaleOnDisk(
        vaultPath: String,
        step: ActionStep,
        path: RelativePath,
        earlier: List<ActionStep>
    ): Boolean = noteContentStore
        .read(vaultPath, PlanPaths.originOf(path, earlier).path)
        ?.let { isChanged(it, step, path, earlier) } == true

    private fun isChanged(
        text: String,
        step: ActionStep,
        path: RelativePath,
        earlier: List<ActionStep>
    ): Boolean {
        val isOfPlan =
            PlanPaths.originOf(path, earlier).maker != null || OverwrittenValues.setBefore(step, path, earlier) != null

        if (isOfPlan) return false

        val now = valueIn(text, step.property.orEmpty())
        return now != step.overwritten[path].orEmpty() && now != step.value?.trim()
    }

    private fun valueIn(text: String, key: String): String {
        val content = frontmatterReader.read(NoteDocument.fromText(text).header) as? FrontmatterContent.Properties
        return OverwrittenValues.textOf(content?.properties?.firstOrNull { PropertyKeys.isSame(it.key, key) })
    }
}
