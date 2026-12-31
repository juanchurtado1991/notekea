package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder

internal object NamedFolders {
    /** The vault itself, as the folder of a new note. */
    const val VAULT = "/"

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

        val exact = atPath.filter { it.value == wanted }

        return exact.ifEmpty { atPath }.ifEmpty {
            folders.filter { keyOf(it.value).endsWith("/$key") }
        }
    }

    fun holding(name: String, notes: Collection<NoteEntry>): List<RelativePath> = of(
        name,
        notes.flatMapTo(LinkedHashSet()) { it.file.path.ancestors }
    )

    fun sharedSaid(tool: String, name: String, notes: Collection<NoteEntry>): String? {
        val shared = holding(name, notes)
        if (shared.size < 2) return null

        val paths = shared.joinToString { it.value }

        return "$tool: ${shared.size} folders are named \"$name\" ($paths). Call $tool with " +
            "the whole path of the one the task means, or with each when it means them all."
    }
}
