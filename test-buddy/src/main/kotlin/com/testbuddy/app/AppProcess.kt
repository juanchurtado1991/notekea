package com.testbuddy.app

import com.testbuddy.HostSystem
import java.io.File
import java.lang.ProcessBuilder.Redirect
import java.lang.management.ManagementFactory
import java.nio.file.Files
import java.nio.file.Path

/** Once packaged, the installed app's own program is used, as its runtime may have no `java`. */
internal object AppProcess {
    const val RUNNER_FLAG = "--test-buddy-runner"

    // App Nap slows a covered window's process to a tenth; AppKit reads this default from the command line too.
    private val NO_APP_NAP = listOf("-NSAppSleepDisabled", "YES")

    fun runnerArguments(system: HostSystem = HostSystem.current()): List<String> =
        listOf(RUNNER_FLAG) + if (system == HostSystem.MACOS) NO_APP_NAP else emptyList()

    fun start(
        arguments: List<String>,
        environment: Map<String, String> = emptyMap(),
        log: Path? = null
    ): Process = ProcessBuilder(command() + arguments)
        .apply {
            environment().putAll(environment)
            if (log == null) redirectErrorStream(true) else redirectError(Redirect.appendTo(log.toFile()))
        }.start()

    private fun command(): List<String> {
        val java = Path.of(
            System.getProperty("java.home"),
            "bin",
            if (isWindows()) "java.exe" else "java"
        )

        val mainClass = System
            .getProperty("sun.java.command")
            .orEmpty()
            .substringBefore(' ')

        val classPath = System.getProperty("java.class.path").orEmpty()

        val isDevelopment =
            Files.isExecutable(java) &&
                mainClass.isNotBlank() &&
                !mainClass.endsWith(".jar")

        if (isDevelopment) {
            val options = ManagementFactory
                .getRuntimeMXBean()
                .inputArguments
                .filterNot { it.startsWith("-agentlib") }

            return listOf(java.toString()) + options + listOf("-cp", classPath, mainClass)
        }

        return listOf(
            ProcessHandle
                .current()
                .info()
                .command()
                .orElseThrow()
        )
    }

    private fun isWindows() = File.separatorChar == '\\'
}
