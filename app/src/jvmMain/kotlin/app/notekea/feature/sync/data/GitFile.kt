package app.notekea.feature.sync.data

import org.eclipse.jgit.lib.FileMode
import org.eclipse.jgit.lib.ObjectId

internal data class GitFile(val mode: FileMode, val blob: ObjectId) {
    val isLink: Boolean get() = mode == FileMode.GITLINK
}
