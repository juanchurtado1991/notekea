package app.notekea.feature.settings.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.platform.domain.ProjectPages
import app.notekea.feature.settings.domain.update.PublishedVersion
import app.notekea.feature.settings.domain.update.ReleaseSource
import app.notekea.feature.settings.domain.update.UpdateError
import co.touchlab.kermit.Logger
import com.ghost.serialization.Ghost
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.utils.io.readBuffer
import java.io.IOException
import kotlinx.coroutines.withContext
import kotlinx.io.readString

class GitHubReleaseSource(private val client: HttpClient, private val dispatchers: AppDispatchers) : ReleaseSource {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun newest(): Outcome<PublishedVersion?, UpdateError> = withContext(dispatchers.io) {
        try {
            client
                .prepareGet(ProjectPages.NEWEST_RELEASE_API) { header(HttpHeaders.UserAgent, USER_AGENT) }
                .execute(::versionOf)
        } catch (exception: IOException) {
            logger.w { "GitHub was not reached: ${exception::class.simpleName}" }
            Outcome.Failure(UpdateError.Offline)
        }
    }

    private suspend fun versionOf(response: HttpResponse): Outcome<PublishedVersion?, UpdateError> = when {
        // GitHub answers so while the repository has no finished release.
        response.status == HttpStatusCode.NotFound -> Outcome.Success(null)

        response.status.isSuccess() -> written(response)?.let { Outcome.Success(it) } ?: noAnswer("another shape")

        else -> noAnswer("status ${response.status.value}")
    }

    private suspend fun written(response: HttpResponse): PublishedVersion? {
        val text = response.bodyAsChannel().readBuffer(MAX_BYTES).readString()

        return runCatching { Ghost.deserialize<GitHubRelease>(text) }
            .getOrNull()
            ?.let { PublishedVersion.of(it.tagName) }
    }

    private fun noAnswer(why: String): Outcome<PublishedVersion?, UpdateError> {
        logger.w { "GitHub gave no version: $why" }
        return Outcome.Failure(UpdateError.NoAnswer)
    }

    companion object {
        fun client(): HttpClient = HttpClient(OkHttp) {
            expectSuccess = false
            install(HttpTimeout) { requestTimeoutMillis = TIMEOUT_MILLIS }
        }

        private const val LOG_TAG = "GitHubReleaseSource"
        private const val USER_AGENT = "Notekea"
        private const val TIMEOUT_MILLIS = 15_000L
        private const val MAX_BYTES = 1_000_000L
    }
}
