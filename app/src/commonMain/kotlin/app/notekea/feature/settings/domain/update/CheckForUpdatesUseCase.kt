package app.notekea.feature.settings.domain.update

import app.notekea.core.common.Outcome
import app.notekea.core.platform.domain.SystemEnvironment

/** Any published version is newer than a candidate or a development build, which come before it. */
class CheckForUpdatesUseCase(private val releases: ReleaseSource, private val systemEnvironment: SystemEnvironment) {
    suspend operator fun invoke(): Outcome<UpdateCheck, UpdateError> = releases.newest().map { newest ->
        val installed = PublishedVersion.of(systemEnvironment.appVersion)

        when {
            newest == null -> UpdateCheck.NonePublished
            installed == null || newest > installed -> UpdateCheck.Available(newest)
            else -> UpdateCheck.UpToDate
        }
    }
}
