package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The folders a written name means, by [nameKeyOf]: the one at that whole path, else those whose path ends with its
 * folder names, whole names only. "Projects/Web" is Work/Projects/Web, "Web" both Projects/Web and Archive/Web, "eb"
 * neither. A name without its accents ("Diseno") is a folder's when none is written so.
 */
internal object NamedFolders {
    /** One is the folder meant, several share the name, none has it. */
    fun of(name: String, folders: Collection<RelativePath>): List<RelativePath> {
        val wanted = name.trim().trim('/')
        if (wanted.isEmpty()) return emptyList()

        return keyed(wanted, folders, ::nameKeyOf).ifEmpty { keyed(wanted, folders, TextFolder::fold) }
    }

    private fun keyed(
        wanted: String,
        folders: Collection<RelativePath>,
        keyOf: (String) -> String
    ): List<RelativePath> {
        val key = keyOf(wanted)
        val atPath = folders.filter { keyOf(it.value) == key }

        // Two folders whose names differ in case alone, or in how an accent is written, are told apart by it.
        val exact = atPath.filter { it.value == wanted }

        return exact.ifEmpty { atPath }.ifEmpty {
            folders.filter { keyOf(it.value).endsWith("/$key") }
        }
    }

    /** As [of], among the folders [notes] are in. */
    fun holding(name: String, notes: Collection<NoteEntry>): List<RelativePath> = of(
        name,
        notes.flatMapTo(LinkedHashSet()) { it.file.path.ancestors }
    )

    /** What [tool] says when several folders of [notes] have [name] (Projects/Web, Archive/Web); null for one. */
    fun sharedSaid(tool: String, name: String, notes: Collection<NoteEntry>): String? {
        val shared = holding(name, notes)
        if (shared.size < 2) return null

        val paths = shared.joinToString { it.value }

        return "$tool: ${shared.size} folders are named \"$name\" ($paths). Call $tool with " +
            "the whole path of the one the task means, or with each when it means them all."
    }
}
