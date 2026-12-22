package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Pins every blind exam's fields in order: `BlindPool.sampleOf` shuffles them by seed, so a moved or changed case makes
 * runs no longer comparable.
 */
class BlindGoldenTest {
    private val golden = File("src/jvmTest/resources/eval/blind-exams.txt")

    private fun written(): String = buildString {
        (BlindExams.all + BlindPool.all).forEach {
            exam(it.id, it.vault, it.isSealed, it.cases)
        }
    }

    private fun StringBuilder.exam(
        id: String,
        vault: String,
        isSealed: Boolean,
        cases: List<AgentWideCase>
    ) {
        appendLine("exam $id | $vault | sealed=$isSealed")

        cases.forEach {
            appendLine("  task=${it.task}")
            appendLine("    kind=${it.kind} ends=${it.ends} tools=${it.tools}")
            appendLine("    holds=${it.holds} computed=${it.computed} lacks=${it.lacks}")
        }
    }

    @Test
    fun `the blind exams are the ones the logged runs measured, case by case and in order`() {
        // Written once, from the exams as they were, and committed: a missing file is written and fails the run.
        if (!golden.exists()) {
            golden.parentFile.mkdirs()
            golden.writeText(written())
            fail("${golden.path} was written: check it and commit it")
        }

        assertEquals(
            golden.readText(),
            written()
        )
    }
}
