package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath

/** Where an update of the web sources stands. */
sealed interface UpdateStep {
    /** Page [done] + 1 of [total] is being read again. */
    data class Reading(
        val done: Int,
        val total: Int,
        val url: String
    ) : UpdateStep

    /**
     * It ended: the notes whose page changed ([updated]), the notes of pages that are new ([added]), how many were the
     * same, how many pages could not be read, the notes left alone because the person wrote in the article of a page that
     * changed ([edited]), and those of [updated] whose earlier text is in the vault's trash, as nobody can tell whether
     * the person wrote in it ([copied]).
     */
    data class Done(
        val updated: List<RelativePath> = emptyList(),
        val added: List<RelativePath> = emptyList(),
        val unchanged: Int = 0,
        val failed: Int = 0,
        val edited: List<RelativePath> = emptyList(),
        val copied: List<RelativePath> = emptyList()
    ) : UpdateStep {
        /** The pages read, whatever came of them. */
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
