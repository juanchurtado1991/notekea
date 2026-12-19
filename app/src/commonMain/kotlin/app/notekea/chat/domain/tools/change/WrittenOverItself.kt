package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext

/**
 * A new note titled as a note of the vault it is written from, or as any other note of the vault the person did not
 * name: that note written again, which a new note of its name cannot be (held-out 16, batch 17b: the café con
 * leche note "made a proper recipe" failed as already there).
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

        // A note of the vault of its name, in any folder, read or not, unless the person wrote that name: "si,
        // guárdalo" under pages on flights was titled Trip to Lisbon, and a second Trip to Lisbon made [[Trip to
        // Lisbon]] mean either (suite3 web 4, the 12B at 4 bits, batches 18f and 18h).
        val name = pathOf(written = title.trim())

        val isNamesake =
            !isItself &&
                !ChangeMisuse.isWritten(value = title, task = context.task) &&
                vault.any { it.substringAfterLast(delimiter = '/') == name }

        val isHeld = when {
            isItself -> context.work.warn(about = WARNED)
            isNamesake -> context.work.warn(about = NAMESAKE)
            else -> false
        }

        if (!isHeld) return null

        // Another note of its name was never asked about: told it could add to it, "si, guárdalo" under flight prices
        // was appended to Projects/Trip to Lisbon (suite3 web 4, the 12B at 4 bits, batch 18k).
        if (isNamesake) {
            return "$tool: not added. \"$title\" is the name of a note already there, which the task does not ask " +
                "to change; give the new note a name of its own."
        }

        // Sent to rewrite_note alone, "actually add it to my garden plan instead" rewrote the whole plan for one tip
        // (suite3 23, batch 18k): text added to it goes at its end, as it will read, not "Add a note to pinch off…"
        // (batch 18l).
        return "$tool: not added. \"$title\" is already there, and a new note cannot take its name. To add text to " +
            "that note, call ${ChangeTools.append.name} with it and the words as they will read there, never what to " +
            "do; to write it again, call ${ChangeTools.rewriteNote.name} with it and what to change."
    }

    private fun pathOf(written: String): String = written.removeSuffix(suffix = ".md").lowercase()

    private const val WARNED = "written over itself"
    private const val NAMESAKE = "named as another note"
}
