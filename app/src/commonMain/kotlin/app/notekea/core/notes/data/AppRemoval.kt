package app.notekea.core.notes.data

import app.notekea.core.common.files.RelativePath
import okio.Path

/** One entry the app moved or put in the trash, or is doing so ([isUnderWay]). */
data class AppRemoval(val path: RelativePath, val record: Path, val isUnderWay: Boolean)
