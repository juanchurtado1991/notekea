package com.testbuddy.app

import com.testbuddy.ManualAnswer
import java.nio.file.Files
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerStoreTest {
    private val file = Files.createTempDirectory("answers").resolve("work/answers.txt")

    @Test
    fun `answers survive with tabs, line breaks and backslashes in a note`() {
        val answers = listOf(
            ManualAnswer.Passed("1"),
            ManualAnswer.Failed(
                "2",
                "a\ttab, a\nbreak and C:\\path",
                "2.png"
            ),
            ManualAnswer.Failed("3", "no picture"),
            ManualAnswer.NotRun("4")
        )

        AnswerStore(file = file).save(answers)
        assertEquals(answers.associateBy { it.id }, AnswerStore(file).load())
    }

    // The code review of 2026-11-22: a note pasted from a Windows file was cut at its first line when read back.
    @Test
    fun `a note with Windows line breaks survives whole`() {
        val answers = listOf(
            ManualAnswer.Failed(
                "5",
                "first\r\nsecond",
                steps = listOf("Paste\r\nthe file")
            )
        )

        AnswerStore(file = file).save(answers)
        assertEquals(answers.associateBy { it.id }, AnswerStore(file).load())
    }

    @Test
    fun `no file and unreadable lines give no answers`() {
        assertEquals(emptyMap(), AnswerStore(file).load())
        Files.createDirectories(file.parent)
        file.writeText("\n7\tunknown\n")
        assertEquals(emptyMap(), AnswerStore(file).load())
    }
}
