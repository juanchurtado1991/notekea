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

/** A property changed since its card was made. Looked for before the plan's first step, whose own changes are not it. */
internal class StaleValues(private val noteContentStore: NoteContentStore) {
    private val frontmatterReader = FrontmatterReader()

    suspend fun problemOf(vaultPath: String, steps: List<ActionStep>): ActionProblem? = steps
        .withIndex()
        .filter { (_, step) -> step.kind == ActionKind.SET_PROPERTY }
        .firstNotNullOfOrNull { (index, step) ->
            val earlier = steps.take(index)

            step.notes
                .firstOrNull { isStale(vaultPath, step, it, earlier) }
                ?.let { ActionProblem.PropertyChanged(it.nameWithoutExtension, step.property.orEmpty()) }
        }

    private suspend fun isStale(
        vaultPath: String,
        step: ActionStep,
        path: RelativePath,
        earlier: List<ActionStep>
    ): Boolean {
        val origin = PlanPaths.originOf(path, earlier)
        val isOfPlan = origin.maker != null || OverwrittenValues.setBefore(step, path, earlier) != null
        if (isOfPlan) return false

        val text = noteContentStore.read(vaultPath, origin.path) ?: return false
        val now = valueIn(text, step.property.orEmpty())
        return now != step.overwritten[path].orEmpty() && now != step.value?.trim()
    }

    private fun valueIn(text: String, key: String): String {
        val content = frontmatterReader.read(NoteDocument.fromText(text).header) as? FrontmatterContent.Properties
        return OverwrittenValues.textOf(content?.properties?.firstOrNull { PropertyKeys.isSame(it.key, key) })
    }
}
