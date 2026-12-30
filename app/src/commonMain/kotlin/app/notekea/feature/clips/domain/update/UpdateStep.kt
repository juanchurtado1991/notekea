package app.notekea.feature.clips.domain.update

import app.notekea.core.common.files.RelativePath

sealed interface UpdateStep {
    data class Reading(
        val done: Int,
        val total: Int,
        val url: String
    ) : UpdateStep

    data class Done(
        val updated: List<RelativePath> = emptyList(),
        val added: List<RelativePath> = emptyList(),
        val unchanged: Int = 0,
        val failed: Int = 0,
        val edited: List<RelativePath> = emptyList(),
        val copied: List<RelativePath> = emptyList()
    ) : UpdateStep {
        val read: Int get() = updated.size + added.size + unchanged + edited.size

        operator fun plus(other: Done): Done = Done(
            updated + other.updated,
            added + other.added,
            unchanged + other.unchanged,
            failed + other.failed,
            edited + other.edited,
            copied + other.copied
        )
    }
}
