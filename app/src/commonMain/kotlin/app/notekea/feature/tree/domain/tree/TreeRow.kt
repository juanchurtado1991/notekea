package app.notekea.feature.tree.domain.tree

import app.notekea.core.common.files.RelativePath
import kotlin.time.Instant

sealed interface TreeRow {
    val depth: Int
    val path: RelativePath

    val shownName: String

    data class Folder(
        override val path: RelativePath,
        override val depth: Int,
        val fileCount: Int,
        val isExpanded: Boolean
    ) : TreeRow {
        override val shownName: String get() = path.name
    }

    data class Note(
        override val path: RelativePath,
        override val depth: Int,
        val modifiedAt: Instant?
    ) : TreeRow {
        override val shownName: String get() = path.nameWithoutExtension
    }

    data class File(
        override val path: RelativePath,
        override val depth: Int,
        val modifiedAt: Instant?
    ) : TreeRow {
        override val shownName: String get() = path.name
    }
}
