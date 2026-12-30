package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.RelativePath

data class Remembering(val said: String, val notes: List<RelativePath>) {
    fun lineFor(chosen: RelativePath): String {
        val isShared = notes.count { it.nameWithoutExtension == chosen.nameWithoutExtension } > 1
        return "\"$said\" is [[${if (isShared) chosen.bare() else chosen.nameWithoutExtension}]]"
    }
}
