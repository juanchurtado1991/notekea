package app.notekea.core.notes.domain

import kotlin.jvm.JvmInline

/**
 * A file or folder inside a vault, relative to the vault folder, with `/` as the separator on every operating system
 * so paths compare equal everywhere and can be stored as they are. The vault folder itself is [ROOT] (`""`).
 */
@JvmInline
value class RelativePath(val value: String) {
    val isMarkdown: Boolean
        get() = value.endsWith(suffix = MARKDOWN_EXTENSION, ignoreCase = true)

    /** A JSON Canvas chart's file, whatever case its extension is written in. */
    val isChart: Boolean
        get() = value.endsWith(suffix = ChartFile.EXTENSION, ignoreCase = true)

    val isRoot: Boolean
        get() = value.isEmpty()

    /**
     * False for a path that would leave the vault it is relative to: one that climbs ("..", "."), starts at the
     * disk's root, names a drive or holds an empty segment. What writes a path made of words a model or a page
     * wrote checks it first (the code review of 2026-11-13).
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
        get() = value.substringAfterLast(delimiter = SEPARATOR)

    /** The name without the Markdown extension, as notes are shown and linked (`Tomato plan`). */
    val nameWithoutExtension: String
        get() = if (isMarkdown) name.dropLast(n = MARKDOWN_EXTENSION.length) else name

    /** The containing folder; [ROOT] for top-level entries and null for [ROOT] itself. */
    val parent: RelativePath?
        get() = when {
            isRoot -> {
                null
            }

            SEPARATOR in value -> {
                RelativePath(
                    value = value.substringBeforeLast(delimiter = SEPARATOR)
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
            RelativePath(value = value.substringBefore(delimiter = SEPARATOR))
        } else {
            ROOT
        }

    /** True when the entry or a folder it is in is hidden, named with a dot first: `.obsidian`, `.trash/Old.md`. */
    val isHidden: Boolean
        get() = value.split(SEPARATOR).any { it.startsWith(prefix = HIDDEN_PREFIX) }

    /** The path without its `.md`, as wikilinks and the chat name a note: `Projects/Plan`. */
    fun bare(): String = value.removeSuffix(suffix = MARKDOWN_EXTENSION)

    fun child(name: String): RelativePath = if (isRoot) {
        RelativePath(value = name)
    } else {
        RelativePath(value = value + SEPARATOR + name)
    }

    /** True when this path is [folder] itself or anything inside it; every path is inside [ROOT]. */
    fun isWithin(folder: RelativePath): Boolean =
        folder.isRoot ||
            value == folder.value ||
            // Compared in place, without building the folder's prefix: this runs for every entry of a vault.
            (
                value.length > folder.value.length &&
                    value.startsWith(prefix = folder.value) &&
                    value[folder.value.length] == SEPARATOR_CHAR
                )

    /**
     * [isWithin], whatever the case of [folder]'s names: Notekea's own folders are named in lowercase, a vault's may
     * not be ("Journal"), and the files are found in them all the same.
     */
    fun isWithinIgnoringCase(folder: RelativePath): Boolean =
        folder.isRoot ||
            value.equals(other = folder.value, ignoreCase = true) ||
            value.startsWith(prefix = folder.value + SEPARATOR, ignoreCase = true)

    /** This path after [from] was renamed or moved to [to]; paths outside [from] stay as they are. */
    fun rebased(from: RelativePath, to: RelativePath): RelativePath = if (isWithin(folder = from)) {
        RelativePath(value = to.value + value.removePrefix(prefix = from.value))
    } else {
        this
    }

    companion object {
        const val MARKDOWN_EXTENSION = ".md"
        const val SEPARATOR = "/"
        private const val HIDDEN_PREFIX = "."
        private const val SEPARATOR_CHAR = '/'
        val ROOT = RelativePath(value = "")
    }
}
