package app.notekea.feature.meetings.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.FakeClock
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.download.domain.FakeDownloadStorage
import app.notekea.core.download.domain.FakeFileDownloader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CoroutineSpeechModelInstallerTest {
    private val storage = FakeDownloadStorage()
    private val downloader = FakeFileDownloader(storage)

    @Test
    fun `the model is downloaded whole, and deleted whole`() = runTest {
        val installer = installer()
        advanceUntilIdle()
        assertEquals(listOf(false, null), installer.state.value.let { listOf(it.isInstalled, it.installation) })

        installer.start()
        advanceUntilIdle()
        assertEquals(listOf(true, null), installer.state.value.let { listOf(it.isInstalled, it.installation) })
        assertEquals(SpeechModel.files.map { it.fileName }.toSet(), storage.installed)

        installer.delete()
        advanceUntilIdle()
        assertEquals(false, installer.state.value.isInstalled)
        assertEquals(emptySet(), storage.installed)
    }

    @Test
    fun `a paused download goes on from where it was`() = runTest {
        downloader.held += SpeechModel.words.fileName
        val installer = installer()

        installer.start()
        advanceUntilIdle()
        installer.pause()
        advanceUntilIdle()
        assertEquals(
            true,
            installer.state.value.installation
                ?.isPaused
        )

        downloader.held.clear()
        installer.start()
        advanceUntilIdle()

        assertEquals(true, installer.state.value.isInstalled)
        assertEquals(
            listOf(0, SpeechModel.words.sizeBytes / 2),
            downloader.calls.filter { it.first == SpeechModel.words.fileName }.map { it.second }
        )
    }

    private fun TestScope.installer() = CoroutineSpeechModelInstaller(
        DownloadFilesUseCase(storage, downloader),
        storage,
        FakeAppDispatchers(StandardTestDispatcher(testScheduler)),
        FakeClock(Instant.fromEpochMilliseconds(0))
    )
}
