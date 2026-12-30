package com.testbuddy.app

import com.testbuddy.CaseResult
import com.testbuddy.sampleSuite
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutomaticRunTest {
    private val folder = Files.createTempDirectory("automatic-run")

    @Test
    fun `what the app prints never hides an event, nor changes its accents`() {
        val events = mutableListOf<RunnerEvent>()
        val exitCode = CompletableFuture<Int>()
        val log = folder.resolve("run.txt")

        AutomaticRun(log, { events += it }, { exitCode.complete(it) }, { start(it) }).start()

        assertEquals(0, exitCode.get(2, TimeUnit.MINUTES))

        assertEquals(
            listOf(RunnerEvent.Started(PrintingApp.ID), RunnerEvent.Step(PrintingApp.STEP), RunnerEvent.Done),
            events.filter { it !is RunnerEvent.Ended }
        )

        assertEquals(listOf(true), events.filterIsInstance<RunnerEvent.Ended>().map { it.result is CaseResult.Passed })
        assertTrue(PrintingApp.PRINTED in log.readText())
    }

    private fun start(log: Path): Process {
        // The classpath goes in a file: Windows limits a command line to 32,000 characters.
        val classpath = folder.resolve("classpath.txt")
        Files.writeString(classpath, "-cp \"${System.getProperty("java.class.path").replace("\\", "/")}\"")

        return ProcessBuilder(
            File(System.getProperty("java.home"), "bin/java").path,
            // As a Windows console writes, on every system.
            "-Dstdout.encoding=ISO-8859-1",
            "@$classpath",
            PrintingApp::class.java.name
        ).redirectError(ProcessBuilder.Redirect.appendTo(log.toFile())).start()
    }
}

internal object PrintingApp {
    const val ID = "1.1-01"
    const val STEP = "Haz clic en “Añadir”"
    const val PRINTED = "a line a library leaves half way"

    @JvmStatic
    fun main(args: Array<String>) {
        print(PRINTED)

        val suite = sampleSuite {
            automated(ID, "Prints") {
                step(STEP)
                print(PRINTED)
            }
        }

        runAutomatedCases(suite, Files.createTempDirectory("printing-app"))
    }
}
