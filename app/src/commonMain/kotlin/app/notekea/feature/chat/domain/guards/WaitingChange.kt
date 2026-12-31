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

    /** Said again in [other]: by what names it, never by where or when alone. */
    fun isSameAs(other: WaitingChange): Boolean {
        val field = namingOf(kind) ?: return true
        val name = fields[field]
        val said = other.fields[field]

        // Text added that holds all of this one's loses nothing of it.
        val isWithin =
            kind == ActionKind.APPEND_TEXT && name != null && said != null && WholeWord.isIn(said, name)
        return said == name || isWithin
    }

    fun likenessTo(other: WaitingChange): Int = fields.count { (field, value) -> other.fields[field] == value }

    companion object {
        // Said when there is one, beside what each kind needs.
        private val OPTIONAL = setOf(
            ActionField.TEMPLATE,
            ActionField.FOLDER,
            ActionField.SECTION,
            ActionField.TEXT,
            ActionField.DUE
        )

        // Null when a note holds only one: its name, its folder, its text, a value of a property.
        private fun namingOf(kind: ActionKind): ActionField? = when (kind) {
            in ActionKind.ONE_NEW_FILE -> ActionField.TITLE
            ActionKind.NOTES_FROM_TEXT, ActionKind.CREATE_FOLDER -> ActionField.FOLDER
            ActionKind.CLIP_URL -> ActionField.URL
            ActionKind.ADD_TAG -> ActionField.TAG
            ActionKind.LINK_NOTES -> ActionField.TARGET
            ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> ActionField.LINE
            in TEXTS -> ActionField.TEXT
            else -> null
        }

        private val TEXTS = setOf(
            ActionKind.APPEND_TEXT,
            ActionKind.ADD_TASK,
            ActionKind.COMPLETE_TASK,
            ActionKind.REMEMBER,
            ActionKind.FORGET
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
