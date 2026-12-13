package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.NewNotePlace
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether the task names the place a change goes. A folder the vault does not have is named only when the task asks
 * for a folder or says it as a place ("in Drinks"): "make me some flashcards" names no folder "Flashcards", which the
 * model made up, then asked where to put the cards when the vault had none (a fresh batch, 2026-12-13).
 */
internal object PlaceNamed {
    /** Whether [task] names [value], the [field] of a step titled [title], in a vault of [notes]. */
    fun of(
        field: ActionField,
        value: String,
        task: String,
        notes: Collection<NoteEntry>,
        title: String?
    ): Boolean {
        val wanted = value.trim().trim('/')

        val isKept = NewNotePlace.foldersOf(notes = notes).any { folder ->
            listOf(folder.value, folder.name).any { it.equals(wanted, ignoreCase = true) }
        }

        // Accents aside: "en Biología" says the folder the model writes "Biologia".
        val place = placeOf(wanted = TextFolder.fold(text = wanted))

        val isAskedFor = FOLDER_WORD.containsMatchIn(input = task) ||
            place.containsMatchIn(input = TextFolder.fold(text = task))

        val isUnasked =
            field == ActionField.FOLDER &&
                !isKept &&
                !isAskedFor

        if (isUnasked) return false

        return ChangeMisuse.isPlaceWritten(value = value, task = task, title = title)
    }

    // The folder said as a place: "in Drinks", "a shopping list in Lists", "en Recetas", "into my Archive".
    private fun placeOf(wanted: String): Regex = Regex(
        pattern = "\\b(?:in|into|to|under|en|dentro de)\\s+(?:(?:the|my|a|la|el|mi|mis)\\s+)?" +
            Regex.escape(literal = wanted) + "(?![\\p{L}\\p{N}_])",
        option = RegexOption.IGNORE_CASE
    )

    // A folder the task asks for in no word ("a new subfolder", "una carpeta" are asked, the name to ask).
    val FOLDER_WORD = Regex(
        pattern = "\\b(sub)?(folders?|carpetas?|director(y|ies|io|ios))\\b",
        option = RegexOption.IGNORE_CASE
    )
}
