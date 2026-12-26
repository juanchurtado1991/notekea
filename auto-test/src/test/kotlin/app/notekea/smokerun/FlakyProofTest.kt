@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package app.notekea.smokerun

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.NotekeaSuite
import com.testbuddy.CaseResult
import com.testbuddy.SuiteRunner
import com.testbuddy.only
import com.testbuddy.proof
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
        val suite = NotekeaSuite.suite.only(listOf("1.4-03", "1.14-09"))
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

    private fun repeated(name: String, run: () -> Unit) = repeat(times) { time ->
        proof("$name #$time")

        runCatching(run)
            .onSuccess { proof("ok $name") }
            .onFailure { proof("FAILED $name #$time ${it.message?.take(300)}") }
    }
}
