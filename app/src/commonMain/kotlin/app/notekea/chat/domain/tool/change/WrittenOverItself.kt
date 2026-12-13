package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A new note titled as a note of the vault it is written from, or as any note of the vault when it names no folder:
 * that note written again, which a new note of its name cannot be (held-out 16, batch 17b: the café con leche note
 * "made a proper recipe" failed as already there).
 */
internal object WrittenOverItself {
    /** What [tool] says instead of adding [step], sent to rewrite_note once; null for any other step. */
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): String? {
        val title = step[ActionField.TITLE] ?: return null
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return null

        // A folder of its own other than its source's makes another note: "Projects/Budget" from "Meetings/Budget".
        val folder = step[ActionField.FOLDER]?.trim('/')?.lowercase()

        val vault = context.notes.map { pathOf(written = it.file.path.value) }

        val isItself = step.notes.any { note ->
            val path = pathOf(written = note)
            val isNamed = path.substringAfterLast(delimiter = '/') == title.lowercase()
            val parent = path.substringBeforeLast(delimiter = '/', missingDelimiterValue = "")
            val isBeside = folder == null || parent == folder

            isNamed &&
                isBeside &&
                path in vault
        }

        // With no folder of its own, a note of the vault of its name, read or not: "si, guárdalo" under pages on
        // flights was titled Trip to Lisbon, and a second Trip to Lisbon made [[Trip to Lisbon]] mean either (suite3
        // web 4, the 12B at 4 bits, batches 18f and 18h).
        val isNamesake = folder == null && vault.any { it.substringAfterLast(delimiter = '/') == title.lowercase() }

        val isHeld = (isItself || isNamesake) && context.work.warn(about = WARNED)
        if (!isHeld) return null

        return "$tool: not added. \"$title\" is already there, and a new note cannot take its name. To write " +
            "that note again, call rewrite_note with it and what to change; for a new note, give it a name of " +
            "its own."
    }

    private fun pathOf(written: String): String = written.removeSuffix(suffix = ".md").lowercase()

    private const val WARNED = "written over itself"
}
