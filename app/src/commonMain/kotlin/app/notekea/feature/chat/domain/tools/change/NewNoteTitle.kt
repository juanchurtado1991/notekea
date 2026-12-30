package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.NamedFolders
import app.notekea.feature.chat.domain.actions.PlannedStep

/** A "/" is dropped from a file name, so a title written with its folder would never be found later. */
internal object NewNoteTitle {
    private const val SEPARATOR = '/'

    fun placed(step: PlannedStep, notes: Collection<NoteEntry>): PlannedStep {
        if (step.kind == ActionKind.RENAME) return renamed(step, notes)

        val title = step[ActionField.TITLE]?.trim(SEPARATOR).orEmpty()
        val isPath = step.kind in ActionKind.ONE_NEW_NOTE && SEPARATOR in title
        if (!isPath) return step

        val folder = title.substringBeforeLast(SEPARATOR).trim()
        val name = title.substringAfterLast(SEPARATOR).trim()
        val said = step[ActionField.FOLDER]?.trim(SEPARATOR)

        val isFolder = if (said != null) {
            nameKeyOf(said).endsWith(nameKeyOf(folder))
        } else {
            NamedFolders.holding(folder, notes).isNotEmpty()
        }

        if (!isFolder) return step

        return step.copy(
            fields = step.fields +
                (ActionField.TITLE to name) +
                (ActionField.FOLDER to (said ?: folder))
        )
    }

    // A rename keeps the folder, so "Meetings/Stone and Co call" as a title would fail at Do it.
    private fun renamed(step: PlannedStep, notes: Collection<NoteEntry>): PlannedStep {
        val title = step[ActionField.TITLE] ?: return step
        val folder = title.substringBeforeLast(SEPARATOR, "")

        val named = step[ActionField.NOTE]
            ?.removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION)
            .orEmpty()

        val isItsOwn = folder.isNotEmpty() &&
            notes.any {
                val path = it.file.path.bare()
                val isNamed = nameKeyOf("/$path").endsWith(nameKeyOf("/$named"))
                val own = "/${path.substringBeforeLast(SEPARATOR, "")}"
                isNamed && nameKeyOf(own).endsWith(nameKeyOf("/$folder"))
            }

        if (named.isEmpty() || !isItsOwn) return step

        return step.copy(fields = step.fields + (ActionField.TITLE to title.substringAfterLast(SEPARATOR).trim()))
    }
}
