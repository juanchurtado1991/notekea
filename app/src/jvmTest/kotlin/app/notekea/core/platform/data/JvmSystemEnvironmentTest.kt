package app.notekea.core.platform.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JvmSystemEnvironmentTest {
    private val environment = JvmSystemEnvironment()

    @Test
    fun `missing environment variables are null`() {
        assertNull(environment.environmentVariable(MISSING_VARIABLE))
    }

    @Test
    fun `operating system name and user home come from the JVM properties`() {
        assertEquals(
            System.getProperty(OS_NAME_PROPERTY),
            environment.operatingSystemName
        )

        assertEquals(
            System.getProperty(USER_HOME_PROPERTY),
            environment.userHome
        )

        assertTrue(environment.userHome.isNotBlank())
    }

    @Test
    fun `versions come from the JVM, and the app is in development when not packaged`() {
        assertEquals(
            Triple(
                System.getProperty("os.version"),
                System.getProperty("java.version"),
                "development"
            ),
            Triple(
                environment.operatingSystemVersion,
                environment.javaVersion,
                environment.appVersion
            )
        )
    }

    companion object {
        private const val MISSING_VARIABLE = "NOTEKEA_TEST_VARIABLE_THAT_DOES_NOT_EXIST"
        private const val OS_NAME_PROPERTY = "os.name"
        private const val USER_HOME_PROPERTY = "user.home"
    }
}
