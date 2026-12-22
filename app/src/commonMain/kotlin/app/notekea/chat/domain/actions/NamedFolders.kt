package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The folders a written name means, in any case: the one at that whole path, else those whose path ends with its folder
 * names, whole names only. "Projects/Web" is Work/Projects/Web, "Web" both Projects/Web and Archive/Web, "eb" neither.
 */
internal object NamedFolders {
    /** One is the folder meant, several share the name, none has it. */
    fun of(name: String, folders: Collection<RelativePath>): List<RelativePath> {
        val wanted = name.trim().trim('/')
        if (wanted.isEmpty()) return emptyList()

        val atPath = folders.filter { it.value.equals(wanted, true) }

        // Two folders whose names differ in case alone are told apart by it.
        val exact = atPath.filter { it.value == wanted }

        return exact.ifEmpty { atPath }.ifEmpty {
            folders.filter { it.value.endsWith("/$wanted", true) }
        }
    }

    /** As [of], among the folders [notes] are in. */
    fun holding(name: String, notes: Collection<NoteEntry>): List<RelativePath> = of(
        name,
        notes.flatMapTo(LinkedHashSet()) { it.file.path.ancestors }
    )
}
