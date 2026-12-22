package app.notekea.core.notes.domain

import kotlin.jvm.JvmInline

/**
 * A file or folder inside a vault, relative to the vault folder, with `/` as the separator on every operating system
 * so paths compare equal everywhere and can be stored as they are. The vault folder itself is [ROOT] (`""`).
 */
@JvmInline
value class RelativePath(val value: String) {
    val isMarkdown: Boolean
        get() = value.endsWith(MARKDOWN_EXTENSION, true)

    /** A JSON Canvas chart's file, whatever case its extension is written in. */
    val isChart: Boolean
        get() = value.endsWith(ChartFile.EXTENSION, true)

    val isRoot: Boolean
        get() = value.isEmpty()

    /**
     * False for a path that would leave the vault it is relative to: one that climbs ("..", "."), starts at the
     * disk's root, names a drive or holds an empty segment. What writes a path made of words a model or a page
     * wrote checks it first.
     */
    val isInside: Boolean
        get() {
            val segments = value.split(SEPARATOR, "\\")

            val isClimbing = segments.any {
                it == ".." ||
                    it == "." ||
                    it.isEmpty()
            }

            return isRoot || (!isClimbing && ':' !in segments.first())
        }

    /** The last segment: the file or folder name as it is on disk. */
    val name: String
        get() = value.substringAfterLast(SEPARATOR)

    /** The name without the Markdown extension, as notes are shown and linked (`Tomato plan`). */
    val nameWithoutExtension: String
        get() = if (isMarkdown) name.dropLast(MARKDOWN_EXTENSION.length) else name

    /** The containing folder; [ROOT] for top-level entries and null for [ROOT] itself. */
    val parent: RelativePath?
        get() = when {
            isRoot -> {
                null
            }

            SEPARATOR in value -> {
                RelativePath(
                    value.substringBeforeLast(SEPARATOR)
                )
            }

            else -> {
                ROOT
            }
        }

    /** The folder holding this entry: [ROOT] for a top-level entry, and for [ROOT] itself. */
    val folder: RelativePath
        get() = parent ?: ROOT

    /** The top-level folder this entry is in, or [ROOT] for a top-level entry: `Work` for `Work/Projects/Plan.md`. */
    val topFolder: RelativePath
        get() = if (SEPARATOR in value) {
            RelativePath(value.substringBefore(SEPARATOR))
        } else {
            ROOT
        }

    /** True when the entry or a folder it is in is hidden, named with a dot first: `.obsidian`, `.trash/Old.md`. */
    val isHidden: Boolean
        get() = value.split(SEPARATOR).any { it.startsWith(HIDDEN_PREFIX) }

    /** The path without its `.md`, as wikilinks and the chat name a note: `Projects/Plan`. */
    fun bare(): String = value.removeSuffix(MARKDOWN_EXTENSION)

    fun child(name: String): RelativePath = if (isRoot) {
        RelativePath(name)
    } else {
        RelativePath(value + SEPARATOR + name)
    }

    /** True when this path is [folder] itself or anything inside it; every path is inside [ROOT]. */
    fun isWithin(folder: RelativePath): Boolean =
        folder.isRoot ||
            value == folder.value ||
            // Compared in place, without building the folder's prefix: this runs for every entry of a vault.
            (
                value.length > folder.value.length &&
                    value.startsWith(folder.value) &&
                    value[folder.value.length] == SEPARATOR_CHAR
            )

    /**
     * [isWithin], whatever the case of [folder]'s names: Notekea's own folders are named in lowercase, a vault's may
     * not be ("Journal"), and the files are found in them all the same.
     */
    fun isWithinIgnoringCase(folder: RelativePath): Boolean =
        folder.isRoot ||
            value.equals(folder.value, true) ||
            value.startsWith(folder.value + SEPARATOR, true)

    /** This path after [from] was renamed or moved to [to]; paths outside [from] stay as they are. */
    fun rebased(from: RelativePath, to: RelativePath): RelativePath = if (isWithin(from)) {
        RelativePath(to.value + value.removePrefix(from.value))
    } else {
        this
    }

    companion object {
        const val MARKDOWN_EXTENSION = ".md"
        const val SEPARATOR = "/"
        private const val HIDDEN_PREFIX = "."
        private const val SEPARATOR_CHAR = '/'
        val ROOT = RelativePath("")
    }
}
