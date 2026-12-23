package app.notekea.core.notes.domain

import kotlin.jvm.JvmInline

/**
 * Relative to the vault folder, `/`-separated on every system so paths compare equal and store as they are. The vault
 * folder is [ROOT] (`""`).
 */
@JvmInline
value class RelativePath(val value: String) {
    val isMarkdown: Boolean
        get() = value.endsWith(MARKDOWN_EXTENSION, true)

    /** Whatever case its extension is written in. */
    val isChart: Boolean
        get() = value.endsWith(ChartFile.EXTENSION, true)

    val isRoot: Boolean
        get() = value.isEmpty()

    /**
     * False for a path that would leave the vault: one that climbs (`..`, `.`), starts at the root, names a drive or
     * holds an empty segment. Check it before writing model-made paths.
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

    /** As it is on disk. */
    val name: String
        get() = value.substringAfterLast(SEPARATOR)

    /** What follows the last dot of its name, as written (`PNG` for `Photo.PNG`); empty when there is none. */
    val extension: String
        get() = extensionOf(name)

    /** As notes are shown and linked (`Tomato plan`). */
    val nameWithoutExtension: String
        get() = withoutMarkdownExtension(name)

    /** [ROOT] for top-level entries and null for [ROOT] itself. */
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

    /** The folders it is in, the nearest first, without [ROOT]. */
    val ancestors: Sequence<RelativePath>
        get() = generateSequence(parent) { it.parent }.takeWhile { !it.isRoot }

    /** [ROOT] for a top-level entry, and for [ROOT] itself. */
    val folder: RelativePath
        get() = parent ?: ROOT

    /** `Work` for `Work/Projects/Plan.md`; [ROOT] for a top-level entry. */
    val topFolder: RelativePath
        get() = if (SEPARATOR in value) {
            RelativePath(value.substringBefore(SEPARATOR))
        } else {
            ROOT
        }

    /** The entry or a folder it is in starts with a dot: `.obsidian`, `.trash/Old.md`. */
    val isHidden: Boolean
        get() = value.split(SEPARATOR).any { it.startsWith(HIDDEN_PREFIX) }

    /** Without `.md`, as wiki links name a note: `Projects/Plan`. */
    fun bare(): String = withoutMarkdownExtension(value)

    fun child(name: String): RelativePath = if (isRoot) {
        RelativePath(name)
    } else {
        RelativePath(value + SEPARATOR + name)
    }

    /** Whether this is [folder] itself or inside it; every path is inside [ROOT]. */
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
     * [isWithin] with names compared by [nameKeyOf], as a vault may hold a folder of Notekea's or of the settings
     * written otherwise.
     */
    fun isWithinNamed(folder: RelativePath): Boolean =
        isWithin(folder) || RelativePath(nameKeyOf(value)).isWithin(RelativePath(nameKeyOf(folder.value)))

    /**
     * This path from [folder] on (`Work/Plan.md`), empty for [folder] itself; null when it is not [isWithinNamed]. By
     * its folders and never by [folder]'s length, which the vault's own spelling may not have.
     */
    fun insideNamed(folder: RelativePath): String? = when {
        !isWithinNamed(folder) -> {
            null
        }

        folder.isRoot -> {
            value
        }

        else -> {
            value
                .split(SEPARATOR)
                .drop(folder.value.split(SEPARATOR).size)
                .joinToString(SEPARATOR)
        }
    }

    /** Paths outside [from] stay as they are. */
    fun rebased(from: RelativePath, to: RelativePath): RelativePath = if (isWithin(from)) {
        RelativePath(to.value + value.removePrefix(from.value))
    } else {
        this
    }

    companion object {
        const val MARKDOWN_EXTENSION = ".md"
        const val SEPARATOR = "/"
        private const val HIDDEN_PREFIX = "."
        private const val EXTENSION_MARK = '.'
        private const val SEPARATOR_CHAR = '/'
        val ROOT = RelativePath("")

        /** What follows the last dot of [name], as written; empty when there is none. */
        fun extensionOf(name: String): String = name.substringAfterLast(EXTENSION_MARK, "")

        /** [text] without a last `.md` in any case: `Plan.MD` is `Plan`. */
        fun withoutMarkdownExtension(text: String): String = if (text.endsWith(MARKDOWN_EXTENSION, true)) {
            text.dropLast(MARKDOWN_EXTENSION.length)
        } else {
            text
        }
    }
}
