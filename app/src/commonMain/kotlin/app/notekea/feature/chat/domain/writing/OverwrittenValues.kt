package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths

/** What a property's step writes over in each of its notes. */
internal object OverwrittenValues {
    /** What each note has in its file; a note with none is not there. */
    fun of(step: ActionStep, notes: Collection<NoteEntry>, earlier: List<ActionStep>): Map<RelativePath, String> =
        step.notes
            .associateWith { path ->
                textOf(PlanPaths.noteAt(path, earlier, notes)?.metadata?.propertyNamed(step.property.orEmpty()))
            }.filterValues { it.isNotEmpty() }

    /** What each note will have once the [earlier] steps are done, where the step changes it. */
    fun shown(step: ActionStep, earlier: List<ActionStep>): Map<RelativePath, String> = step.notes
        .associateWith { setBefore(step, it, earlier) ?: step.overwritten[it].orEmpty() }
        .filterValues { it.isNotEmpty() && it != step.value?.trim() }

    fun setBefore(step: ActionStep, path: RelativePath, earlier: List<ActionStep>): String? = PlanPaths
        .changesOf(path, earlier)
        .lastOrNull {
            it.kind == ActionKind.SET_PROPERTY && PropertyKeys.isSame(it.property.orEmpty(), step.property.orEmpty())
        }?.value
        ?.trim()

    fun textOf(property: NoteProperty?): String = when (val value = property?.value) {
        // An unread value's source starts with its key.
        is PropertyValue.Other -> {
            value.source
                .substringAfter(FrontmatterBlocks.KEY_SEPARATOR)
                .trimIndent()
                .trim()
        }

        else -> {
            value
                ?.texts
                .orEmpty()
                .joinToString()
                .trim()
        }
    }
}
