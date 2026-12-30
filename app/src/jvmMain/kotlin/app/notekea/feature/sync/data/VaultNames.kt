package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

/** By the names each folder lists: a disk that does not tell capitals apart says a renamed note is still there. */
internal class VaultNames(private val vault: File) {
    private val listings = mutableMapOf<File, Set<String>>()

    /** Throws [FolderUnreadable] when a folder on the way does not say what it holds. */
    fun presenceOf(path: String): NotePresence {
        var place = vault

        path.split(RelativePath.SEPARATOR).forEach { name ->
            if (!Files.isDirectory(place.toPath(), LinkOption.NOFOLLOW_LINKS)) return NotePresence.GONE
            val names = listings.getOrPut(place) { place.list()?.toSet() ?: throw unreadable(place) }
            // iCloud leaves ".Note.md.icloud" where it took "Note.md" to its servers.
            if ("$HIDDEN_PREFIX$name$IN_CLOUD" in names) return NotePresence.IN_CLOUD
            if (name !in names) return NotePresence.GONE

            val child = File(place, name)
            if (!Files.exists(child.toPath(), LinkOption.NOFOLLOW_LINKS)) throw unreadable(place)
            place = child
        }

        return if (isEmptyFolder(place)) NotePresence.GONE else NotePresence.THERE
    }

    /** As its folders spell it, for a disk that takes another spelling as the same name. */
    fun nameOf(path: String): String {
        var place = vault

        return path.split(RelativePath.SEPARATOR).joinToString(RelativePath.SEPARATOR) { name ->
            val names = listings.getOrPut(place) { place.list()?.toSet() ?: throw unreadable(place) }
            val spelled = if (name in names) name else names.firstOrNull { nameKeyOf(it) == nameKeyOf(name) } ?: name
            place = File(place, spelled)
            spelled
        }
    }

    // Left where a note was, or by what was in it, it holds nothing Git would see.
    private fun isEmptyFolder(place: File): Boolean =
        Files.isDirectory(place.toPath(), LinkOption.NOFOLLOW_LINKS) && place.walkTopDown().none { it.isFile }

    private fun unreadable(folder: File) =
        FolderUnreadable(folder.relativeTo(vault).invariantSeparatorsPath.ifEmpty { vault.name })

    private companion object {
        const val HIDDEN_PREFIX = "."
        const val IN_CLOUD = ".icloud"
    }
}
