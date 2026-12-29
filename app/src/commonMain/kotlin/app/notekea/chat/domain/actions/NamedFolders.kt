package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The folders a written name means, by [nameKeyOf]: the one at that whole path, else those whose path ends with its
 * folder names, whole names only. "Projects/Web" is Work/Projects/Web, "Web" both Projects/Web and Archive/Web, "eb"
 * neither.
 */
internal object NamedFolders {
    /** One is the folder meant, several share the name, none has it. */
    fun of(name: String, folders: Collection<RelativePath>): List<RelativePath> {
        val wanted = name.trim().trim('/')
        if (wanted.isEmpty()) return emptyList()

        val key = nameKeyOf(wanted)
        val atPath = folders.filter { nameKeyOf(it.value) == key }

        // Two folders whose names differ in case alone, or in how an accent is written, are told apart by it.
        val exact = atPath.filter { it.value == wanted }

        return exact.ifEmpty { atPath }.ifEmpty {
            folders.filter { nameKeyOf(it.value).endsWith("/$key") }
        }
    }

    /** As [of], among the folders [notes] are in. */
    fun holding(name: String, notes: Collection<NoteEntry>): List<RelativePath> = of(
        name,
        notes.flatMapTo(LinkedHashSet()) { it.file.path.ancestors }
    )

    /**
     * What the tool called [tool] says when several folders of [notes] have [name], which are asked apart, never taken
     * together: "Web" is Projects/Web and Archive/Web (the code review of 2026-12-11). Null when no two have it.
     */
    fun sharedSaid(tool: String, name: String, notes: Collection<NoteEntry>): String? {
        val shared = holding(name, notes)
        if (shared.size < 2) return null

        val paths = shared.joinToString { it.value }

        return "$tool: ${shared.size} folders are named \"$name\" ($paths). Call $tool with " +
            "the whole path of the one the task means, or with each when it means them all."
    }
}
