package app.notekea.query.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.query.domain.QueryTranslation

sealed interface QueryNotice {
    data class Saved(val path: RelativePath) : QueryNotice

    data class AlreadySaved(val path: RelativePath) : QueryNotice

    data object WriteFailed : QueryNotice

    data class NotTranslated(val failure: QueryTranslation.Failure) : QueryNotice
}
