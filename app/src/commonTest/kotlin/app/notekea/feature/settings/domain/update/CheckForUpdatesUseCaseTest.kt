package app.notekea.feature.settings.domain.update

import app.notekea.core.common.Outcome
import app.notekea.core.platform.domain.FakeSystemEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CheckForUpdatesUseCaseTest {
    @Test
    fun `a published version is offered only to an older one`() = runTest {
        val newest = "v1.10.0"

        assertEquals(
            listOf(available(newest), available(newest), UpdateCheck.UpToDate, UpdateCheck.UpToDate),
            listOf("1.0.0", "1.9.9", "1.10.0", "2.0.0").map { checked(it, newest) }
        )
    }

    @Test
    fun `a candidate and a development build are offered any published version`() = runTest {
        assertEquals(
            List(2) { available("v1.0.0") },
            listOf("m5-rc1", "development").map { checked(it, "v1.0.0") }
        )
    }

    @Test
    fun `with nothing published yet it says so`() = runTest {
        assertEquals(UpdateCheck.NonePublished, checked("m5-rc1", null))
    }

    @Test
    fun `an error is told as it is`() = runTest {
        val check = CheckForUpdatesUseCase(
            FakeReleaseSource { Outcome.Failure(UpdateError.Offline) },
            FakeSystemEnvironment("Linux", "/home/ana")
        )

        assertEquals(Outcome.Failure(UpdateError.Offline), check())
    }

    private fun available(tag: String) = UpdateCheck.Available(PublishedVersion.of(tag)!!)

    private suspend fun checked(installed: String, newest: String?): UpdateCheck? = CheckForUpdatesUseCase(
        FakeReleaseSource { Outcome.Success(newest?.let(PublishedVersion::of)) },
        FakeSystemEnvironment("Linux", "/home/ana", appVersion = installed)
    ).invoke().valueOrNull()
}
