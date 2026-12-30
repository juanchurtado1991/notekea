package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths

/** What each note of a property's step holds there now, once the steps before it are done. */
internal object OverwrittenValues {
    fun of(step: ActionStep, notes: Collection<NoteEntry>, earlier: List<ActionStep>): Map<RelativePath, String> {
        val key = step.property.orEmpty()

        return step.notes
            .associateWith { path -> earlierIn(path, key, earlier) ?: heldIn(path, key, notes, earlier) }
            .filterValues { it.isNotBlank() && it != step.value?.trim() }
    }

    private fun earlierIn(path: RelativePath, key: String, earlier: List<ActionStep>): String? = PlanPaths
        .changesOf(path, earlier)
        .lastOrNull { it.kind == ActionKind.SET_PROPERTY && PropertyKeys.isSame(it.property.orEmpty(), key) }
        ?.value
        ?.trim()

    private fun heldIn(
        path: RelativePath,
        key: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>
    ): String {
        val value = PlanPaths
            .noteAt(path, earlier, notes)
            ?.metadata
            ?.propertyNamed(key)
            ?.value

        return when (value) {
            // An unread value's source starts with its key.
            is PropertyValue.Other -> {
                value.source
                    .substringAfter(FrontmatterBlocks.KEY_SEPARATOR)
                    .trimIndent()
                    .trim()
            }

            else -> {
                value?.texts.orEmpty().joinToString()
            }
        }
    }
}
