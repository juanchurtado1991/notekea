package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.WholeWord
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep

/** What a step does to one of its notes. */
internal data class WaitingChange(
    val kind: ActionKind,
    val fields: Map<ActionField, String>,
    val at: RelativePath?
) {
    // Either kind of new note may write the one asked for, whatever notes it is written from.
    val place: List<String>
        get() = listOf(
            if (kind in ActionKind.ONE_NEW_NOTE) ActionKind.CREATE_NOTE.written else kind.written,
            fields[ActionField.PROPERTY].orEmpty().lowercase(),
            at?.value.orEmpty()
        )

    val isOneOfItsPlace: Boolean get() = kind in ONE_OF_ITS_PLACE

    fun likenessTo(other: WaitingChange): Int = fields.entries.sumOf { (field, value) ->
        val said = other.fields[field]

        when {
            said == null -> 0

            said == value -> SAME

            // "Milk" made "whole milk" is the same one, said better.
            WholeWord.isIn(said, value) || WholeWord.isIn(value, said) -> LONGER

            else -> 0
        }
    }

    companion object {
        private const val SAME = 2
        private const val LONGER = 1

        // A note has one name and one folder.
        private val ONE_OF_ITS_PLACE = setOf(ActionKind.RENAME, ActionKind.MOVE)

        // Said when there is one, beside what each kind needs.
        private val OPTIONAL = setOf(
            ActionField.TEMPLATE,
            ActionField.FOLDER,
            ActionField.SECTION,
            ActionField.TEXT,
            ActionField.DUE
        )

        fun allOf(steps: List<ActionStep>): List<WaitingChange> = steps
            .filter { it.kind.isConfirmed }
            .flatMap { step -> placesOf(step).map { WaitingChange(step.kind, fieldsOf(step), it) } }

        fun toldOf(changes: List<WaitingChange>): String = changes
            .groupBy { it.kind to it.fields.values.toList() }
            .map { (change, notes) ->
                val (kind, values) = change
                val named = notes.mapNotNull { it.at?.bare() }.joinToString()
                (listOf("${kind.written} $named".trim()) + values).joinToString()
            }.joinToString("; ")

        private fun placesOf(step: ActionStep): List<RelativePath?> =
            if (step.kind in ActionKind.NEW_FILES) listOf(null) else step.notes.ifEmpty { listOf(folderAt(step)) }

        private fun folderAt(step: ActionStep): RelativePath? = step.folder?.takeIf { step.kind.isOnNote }

        private fun fieldsOf(step: ActionStep): Map<ActionField, String> = listOf(
            ActionField.PROPERTY to step.property,
            ActionField.TITLE to step.title,
            ActionField.TEMPLATE to step.template?.bare(),
            ActionField.FOLDER to step.folder?.takeUnless { it == folderAt(step) }?.bare(),
            ActionField.TARGET to step.target?.bare(),
            ActionField.SECTION to step.section,
            ActionField.LINE to step.line,
            ActionField.VALUE to step.value,
            ActionField.TAG to step.tag,
            ActionField.TEXT to step.text,
            ActionField.URL to step.url,
            ActionField.DUE to step.due
        ).filter { (field) -> field in step.kind.needs || field in OPTIONAL }
            .mapNotNull { (field, value) -> value?.trim()?.takeIf { it.isNotEmpty() }?.let { field to it } }
            .toMap()
    }
}
