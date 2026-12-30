package app.notekea.feature.meetings.data

import app.notekea.core.common.Outcome
import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.llm.domain.ModelTurn
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.meetings.domain.SoundFrames
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/** With the real speech model, when its files are in the folder given as -PchatModels. */
class LlamaSpeechReaderChatModelTest {
    private val models = DownloadFolder(Path.of(System.getProperty("notekea.chat.models")))
    private val turn = ModelTurn()

    @Test
    fun `it lets the chat have the memory in the middle, and reads every sound once`() = runBlocking {
        assumeTrue(SpeechModel.files.all { Files.isRegularFile(models.installed(it)) })
        val natives = Files.createTempDirectory("notekea-natives").toString()
        val reader = LlamaSpeechReader(models, natives, JvmAppDispatchers(), turn)
        val happened = mutableListOf<String>()

        val read = reader.read(3, { Outcome.Success(quiet()) }, { happened += "waits" }) { index, _ ->
            happened += "$index"

            if (index == 0) {
                launch(start = CoroutineStart.UNDISPATCHED) {
                    turn.take()
                    happened += "chat"
                    turn.giveBack()
                }
            }
        }

        assertEquals(Outcome.Success(Unit), read)
        assertEquals(listOf("0", "chat", "1", "2"), happened - "waits")
    }

    private fun quiet() = WaveHeader.of(SoundFrames.BYTES_PER_SECOND.toLong()).readByteArray() +
        ByteArray(SoundFrames.BYTES_PER_SECOND)
}
