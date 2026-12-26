@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package app.notekea.smokerun

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.NotekeaSuite
import com.testbuddy.CaseResult
import com.testbuddy.SuiteRunner
import com.testbuddy.only
import com.testbuddy.proof
import kotlinx.coroutines.launch
import java.nio.file.Files
import kotlin.test.Test

class FlakyProofTest {
    private val times = System.getenv("PROOF_TIMES")?.toInt() ?: 1

    @Test
    fun template() = repeated("template") {
        smokeRun("templates") { app ->
            openVault(app, SAMPLE_VAULT, "Home")
            openNote("Pancakes", "Rest the batter")
            pressShortcut(Key.T)
            waitForText("Find a template to insert")
            waitForText("Meeting")
        }
    }

    @Test
    fun personal() = repeated("personal") {
        smokeRun("personal", listOf("Personal Notes")) { app ->
            openVault(app, "Personal Notes", "Welcome")

            listOf(
                "Arepas",
                "Pasta e fagioli",
                "Lisbon trip",
                "Packing checklist",
                "Tomato plan",
                "Reading list",
                "Welcome",
                "2026-10-20",
                "2026-10-21",
                "2026-10-22"
            ).forEach { openNote(it, it) }
        }
    }

    @Test
    fun cases() {
        val suite = NotekeaSuite.suite.only(listOf("1.4-03", "1.9-06", "1.14-09"))
        val runner = SuiteRunner(suite, Files.createTempDirectory("proof"))

        repeat(times) { time ->
            suite.automated.forEach { case ->
                proof("case ${case.id} #$time")

                when (val result = runner.run(case)) {
                    is CaseResult.Failed -> proof("FAILED ${case.id} #$time ${result.message} ${result.steps}")
                    else -> proof("ok ${case.id}")
                }
            }
        }
    }

    // A disk that keeps every read and write waiting, as a busy machine's does.
    @org.junit.jupiter.api.BeforeEach
    fun slowDisk() {
        val busy = System.getenv("PROOF_BUSY").orEmpty()

        kotlin.concurrent.thread(isDaemon = true) {
            val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob())

            while (true) {
                if ("io" in busy) {
                    repeat(64) { scope.launch(kotlinx.coroutines.Dispatchers.IO) { Thread.sleep(150) } }
                }

                if ("default" in busy) {
                    repeat(8) { scope.launch(kotlinx.coroutines.Dispatchers.Default) { Thread.sleep(150) } }
                }

                Thread.sleep(220)
            }
        }
    }

    private fun repeated(name: String, run: () -> Unit) = repeat(times) { time ->
        proof("$name #$time")

        runCatching(run)
            .onSuccess { proof("ok $name") }
            .onFailure { proof("FAILED $name #$time ${it.message?.take(300)}") }
    }
}
