package app.notekea.core.common.files

import kotlin.jvm.JvmInline

/** Always `/`-separated on every system so paths compare equal and store as they are. */
@JvmInline
value class RelativePath(val value: String) {
    val isMarkdown: Boolean
        get() = value.endsWith(MARKDOWN_EXTENSION, true)

    val isChart: Boolean
        get() = value.endsWith(ChartFile.EXTENSION, true)

    val isRoot: Boolean
        get() = value.isEmpty()

    /** Check before writing model-made paths. */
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

    val name: String
        get() = value.substringAfterLast(SEPARATOR)

    val extension: String
        get() = extensionOf(name)

    val nameWithoutExtension: String
        get() = withoutMarkdownExtension(name)

    val parent: RelativePath?
        get() = when {
            isRoot -> {
                null
            }

            SEPARATOR in value -> {
                RelativePath(value.substringBeforeLast(SEPARATOR))
            }

            else -> {
                ROOT
            }
        }

    val ancestors: Sequence<RelativePath>
        get() = generateSequence(parent) { it.parent }.takeWhile { !it.isRoot }

    val folder: RelativePath
        get() = parent ?: ROOT

    val topFolder: RelativePath
        get() = if (SEPARATOR in value) {
            RelativePath(value.substringBefore(SEPARATOR))
        } else {
            ROOT
        }

    val isHidden: Boolean
        get() = value.split(SEPARATOR).any { it.startsWith(HIDDEN_PREFIX) }

    fun bare(): String = withoutMarkdownExtension(value)

    fun child(name: String): RelativePath = if (isRoot) {
        RelativePath(name)
    } else {
        RelativePath(value + SEPARATOR + name)
    }

    fun isWithin(folder: RelativePath): Boolean =
        folder.isRoot ||
            value == folder.value ||
            (
                value.length > folder.value.length &&
                    value.startsWith(folder.value) &&
                    value[folder.value.length] == SEPARATOR_CHAR
            )

    fun isWithinNamed(folder: RelativePath): Boolean =
        isWithin(folder) || RelativePath(nameKeyOf(value)).isWithin(RelativePath(nameKeyOf(folder.value)))

    /** Works by folders, never by [folder]'s length, which the vault's spelling may not match. */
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

        fun extensionOf(name: String): String = name.substringAfterLast(EXTENSION_MARK, "")

        fun withoutMarkdownExtension(text: String): String = if (text.endsWith(MARKDOWN_EXTENSION, true)) {
            text.dropLast(MARKDOWN_EXTENSION.length)
        } else {
            text
        }
    }
}
