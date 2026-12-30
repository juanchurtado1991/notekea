package app.notekea.feature.sync.data

import java.text.Normalizer
import org.eclipse.jgit.ignore.IgnoreNode
import org.eclipse.jgit.lib.Repository

/**
 * Lists of ignored files as Git reads them, which its library does not: past a byte order mark, and with no regard for
 * capitals where the repository or the disk has none.
 */
internal class IgnoreReader(repository: Repository) {
    private val isCaseTold = !repository.config.getBoolean(CORE, IGNORE_CASE, false) && CaseTwins.isCaseTold(repository)

    fun nodeOf(rules: ByteArray): IgnoreNode = IgnoreNode().apply {
        parse(alike(rules.decodeToString().removePrefix(BYTE_ORDER_MARK)).byteInputStream())
    }

    /** Null when no line speaks of it. */
    fun isIgnored(node: IgnoreNode, path: String, isFolder: Boolean): Boolean? =
        node.checkIgnored(alike(path), isFolder)

    private fun alike(text: String): String {
        val composed = Normalizer.normalize(text, Normalizer.Form.NFC)
        return if (isCaseTold) composed else composed.lowercase()
    }

    private companion object {
        const val CORE = "core"
        const val IGNORE_CASE = "ignorecase"
        const val BYTE_ORDER_MARK = "\uFEFF"
    }
}
