package app.notekea.feature.query.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.query.domain.describe.QueryTranslation

sealed interface QueryNotice {
    data class Saved(val path: RelativePath) : QueryNotice

    data class AlreadySaved(val path: RelativePath) : QueryNotice

    data object WriteFailed : QueryNotice

    data class NotTranslated(val failure: QueryTranslation.Failure) : QueryNotice
}
