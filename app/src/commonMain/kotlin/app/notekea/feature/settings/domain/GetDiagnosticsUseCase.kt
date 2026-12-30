package app.notekea.feature.settings.domain

import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.SPACE
import app.notekea.core.logging.domain.LogStore
import app.notekea.core.platform.domain.SystemEnvironment

class GetDiagnosticsUseCase(private val systemEnvironment: SystemEnvironment, private val logStore: LogStore) {
    suspend operator fun invoke(): String {
        val header = listOf(
            TITLE,
            VERSION_LABEL + systemEnvironment.appVersion,
            OS_LABEL + systemEnvironment.operatingSystemName + SPACE +
                systemEnvironment.operatingSystemVersion,
            JAVA_LABEL + systemEnvironment.javaVersion
        )

        val log = logStore.recentLines(count = LOG_LINES).ifEmpty { listOf(NO_LOG) }

        return (header + LOG_TITLE + log).joinToString(NEW_LINE, postfix = NEW_LINE)
    }

    companion object {
        const val LOG_LINES = 100
        private const val TITLE = "Notekea diagnostics"
        private const val VERSION_LABEL = "Version: "
        private const val OS_LABEL = "OS: "
        private const val JAVA_LABEL = "Java: "
        private const val LOG_TITLE = "Recent log:"
        private const val NO_LOG = "(nothing logged yet)"
    }
}
