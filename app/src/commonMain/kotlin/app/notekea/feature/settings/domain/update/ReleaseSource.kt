package app.notekea.feature.settings.domain.update

import app.notekea.core.common.Outcome

fun interface ReleaseSource {
    /** The newest version published, never a candidate or a draft; null while there is none. */
    suspend fun newest(): Outcome<PublishedVersion?, UpdateError>
}
