package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.RelativePath

/**
 * What a question back can be remembered as: the task's words that meant any of [notes] ([said], "Laura"), so the
 * answer chosen becomes `"Laura" is [[Laura Castro]]`, built by the app and never by the model.
 */
data class Remembering(
    val said: String,
    val notes: List<RelativePath>
) {
    /** The memory's line for the [chosen] note: by its name, or by its path when another of [notes] shares it. */
    fun lineFor(chosen: RelativePath): String {
        val isShared = notes.count { it.nameWithoutExtension == chosen.nameWithoutExtension } > 1
        return "\"$said\" is [[${if (isShared) chosen.bare() else chosen.nameWithoutExtension}]]"
    }
}
