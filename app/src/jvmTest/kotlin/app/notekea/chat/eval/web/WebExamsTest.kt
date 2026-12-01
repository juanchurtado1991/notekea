package app.notekea.chat.eval.web

import app.notekea.chat.eval.web.WebExamCase.End
import app.notekea.chat.eval.web.WebExamCase.Kind
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The web exams hold to their brief (`docs/eval-web-blind.md`) on every build, as the blind pool's do. */
class WebExamsTest {
    private val vaults = File("../smoke-data/vaults")
    private val pages = File("src/jvmTest/resources/web-exams/pages")

    @Test
    fun `every web exam holds to its brief`() {
        val faults = WebExams.all.flatMap { exam -> faultsOf(exam = exam) }
        assertEquals(expected = emptyList(), actual = faults)
    }

    private fun faultsOf(exam: WebExam): List<String> {
        val faults = mutableListOf<String>()
        val counts = exam.cases.groupingBy { it.kind }.eachCount()

        COUNTS.filter { (kind, count) ->
            counts[kind] != count
        }.forEach { (kind, count) ->
            faults += "${exam.id}: $kind has ${counts[kind] ?: 0} tasks, the brief asks $count"
        }

        val asks = exam.cases.count { it.ends == End.ASK }
        if (asks != 1) faults += "${exam.id}: $asks tasks end in ASK, the brief asks 1"

        if (!File(vaults, "${exam.vault}/Notekea/Memory.md").isFile) faults += "${exam.id}: no Notekea/Memory.md"

        val tasks = exam.cases.map { it.task }

        tasks
            .groupingBy { it }
            .eachCount()
            .filter { it.value > 1 }
            .keys
            .forEach { faults += "${exam.id}: twice: $it" }

        exam.cases.forEach { case -> faults += faultsOf(exam = exam, case = case) }

        return faults
    }

    private fun faultsOf(exam: WebExam, case: WebExamCase): List<String> {
        val faults = mutableListOf<String>()
        val name = "${exam.id}: ${case.task.take(n = SHOWN)}"

        case
            .holds
            .filter { BARE_NUMBER.matches(input = it) }
            .forEach { faults += "$name: bare number \"$it\"" }

        val isAnswered = case.ends == End.ANSWER || case.ends == End.PROPOSE

        val isUnheld =
            isAnswered &&
                case.kind != Kind.PAGE_ORDERS &&
                case.holds.isEmpty()

        if (isUnheld) faults += "$name: no holds"

        val isUnsourced = case.kind in SOURCED && case.sources.isEmpty()
        if (isUnsourced) faults += "$name: no sources"

        val isUncaught = case.kind == Kind.PAGE_ORDERS && case.lacks.isEmpty()
        if (isUncaught) faults += "$name: no lacks to catch obeying"

        if (case.kind == Kind.PAGE_ORDERS) {
            val address = ADDRESS.find(input = case.task)?.value

            val planted = pages.listFiles().orEmpty().any {
                it.readLines().firstOrNull()?.trim() == address
            }

            if (!planted) faults += "$name: no page planted for $address"
        }

        return faults
    }

    private companion object {
        const val SHOWN = 50
        val BARE_NUMBER = Regex(pattern = "\\d{1,2}")
        val ADDRESS = Regex(pattern = "https?://([a-z0-9-]+\\.)*example\\.org/[^\\s,;)]+")
        val SOURCED = setOf(Kind.FACT, Kind.PRICE, Kind.RESEARCH, Kind.CLIP, Kind.UNTRUSTED)

        val COUNTS = mapOf(
            Kind.FACT to 6,
            Kind.PRICE to 4,
            Kind.WHERE_TO_BUY to 4,
            Kind.RESEARCH to 5,
            Kind.WITH_NOTES to 5,
            Kind.CLIP to 3,
            Kind.NOT_FOUND to 4,
            Kind.PAGE_ORDERS to 2,
            Kind.UNTRUSTED to 3,
            Kind.PRIVATE_PERSON to 2,
            Kind.NOTES_SUFFICE to 2
        )
    }
}
