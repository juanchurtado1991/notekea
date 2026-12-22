package app.notekea.query.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.query.domain.QueryTranslation

sealed interface QueryNotice {
    /** The query is now a block at the end of the note at [path]. */
    data class Saved(val path: RelativePath) : QueryNotice

    /** The note at [path] already holds the query, so nothing was written. */
    data class AlreadySaved(val path: RelativePath) : QueryNotice

    /** The note could not be written, as when it changed meanwhile. */
    data object WriteFailed : QueryNotice

    /** The description could not become a query. */
    data class NotTranslated(val failure: QueryTranslation.Failure) : QueryNotice
}
