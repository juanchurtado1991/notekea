package app.notekea.video.player

import kotlin.test.Test
import kotlin.test.assertEquals

/** How Notekea starts itself again for the YouTube player, for each way it can have been started. */
class RelaunchCommandTest {
    @Test
    fun `a java -jar run starts java again with its options and its jar`() {
        val command = RelaunchCommand.of(
            current = JAVA,
            javaCommand = "/home/ana/Notekea-linux-x64-1.0.0.jar",
            classPath = "/home/ana/Notekea-linux-x64-1.0.0.jar",
            jvmOptions = listOf(OPTION, "-agentlib:jdwp=transport=dt_socket")
        )

        assertEquals(
            expected = listOf(JAVA, OPTION, "-jar", "/home/ana/Notekea-linux-x64-1.0.0.jar"),
            actual = command
        )
    }

    @Test
    fun `a development run starts java again with its class path and main class`() {
        val command = RelaunchCommand.of(
            current = JAVA,
            javaCommand = "app.notekea.MainKt --some-argument",
            classPath = CLASS_PATH,
            jvmOptions = listOf(OPTION)
        )

        assertEquals(
            expected = listOf(JAVA, OPTION, "-cp", CLASS_PATH, "app.notekea.MainKt"),
            actual = command
        )
    }

    @Test
    fun `an installed Notekea runs its own launcher`() {
        val command = RelaunchCommand.of(
            current = "/opt/notekea/bin/Notekea",
            javaCommand = "app.notekea.MainKt",
            classPath = CLASS_PATH,
            jvmOptions = listOf(OPTION)
        )

        assertEquals(expected = listOf("/opt/notekea/bin/Notekea"), actual = command)
    }

    @Test
    fun `java on Windows is recognized by its exe name`() {
        val java = "C:\\Program Files\\Java\\bin\\java.exe"

        val command = RelaunchCommand.of(
            current = java,
            javaCommand = "C:\\Users\\ana\\Notekea.jar",
            classPath = "C:\\Users\\ana\\Notekea.jar",
            jvmOptions = emptyList()
        )

        assertEquals(
            expected = listOf(java, "-jar", "C:\\Users\\ana\\Notekea.jar"),
            actual = command
        )
    }

    private companion object {
        const val CLASS_PATH = "/repo/app/build/classes:/repo/libs/a.jar"
        const val JAVA = "/usr/lib/jvm/jdk-21/bin/java"
        const val OPTION = "-Xmx2g"
    }
}
