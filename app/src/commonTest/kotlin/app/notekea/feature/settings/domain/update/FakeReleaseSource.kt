package app.notekea.feature.settings.domain.update

import app.notekea.core.common.Outcome
import kotlinx.coroutines.delay

class FakeReleaseSource(private val answer: () -> Outcome<PublishedVersion?, UpdateError>) : ReleaseSource {
    var asked = 0
        private set

    override suspend fun newest(): Outcome<PublishedVersion?, UpdateError> {
        asked++
        delay(NETWORK_MILLIS)
        return answer()
    }

    private companion object {
        const val NETWORK_MILLIS = 300L
    }
}
