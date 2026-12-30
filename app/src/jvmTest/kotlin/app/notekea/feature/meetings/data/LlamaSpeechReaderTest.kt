package app.notekea.feature.meetings.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.llm.domain.ModelTurn
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.meetings.domain.MeetingError
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteExisting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class LlamaSpeechReaderTest {
    @Test
    fun `the engine does not keep in memory the sound it read`() {
        val folder = DownloadFolder(Path.of("models"))
        val reader = LlamaSpeechReader(folder, "natives", JvmAppDispatchers(), ModelTurn())

        val options = reader.parameters().toArray().toList()

        assertEquals("0", options[options.indexOf("--cache-ram") + 1])
    }

    @Test
    fun `without its model it says so and reads no sound`() = runTest {
        val folder = createTempDirectory()
        val dispatchers = FakeAppDispatchers(StandardTestDispatcher(testScheduler))
        val reader = LlamaSpeechReader(DownloadFolder(folder), folder.toString(), dispatchers, ModelTurn())

        val read = reader.read(
            1,
            { error("No sound was needed") },
            { error("Nothing to wait for") }
        ) { _, _ -> error("Nothing was read") }

        assertEquals(Outcome.Failure(MeetingError.NoModel), read)
        assertTrue(reader.freed(1.seconds))
        folder.deleteExisting()
    }
}
