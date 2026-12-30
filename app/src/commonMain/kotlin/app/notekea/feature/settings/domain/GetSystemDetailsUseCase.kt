package app.notekea.feature.settings.domain

import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.SPACE
import app.notekea.core.platform.domain.SystemEnvironment

class GetSystemDetailsUseCase(private val systemEnvironment: SystemEnvironment) {
    operator fun invoke(): String = listOf(
        VERSION_LABEL + systemEnvironment.appVersion,
        OS_LABEL + systemEnvironment.operatingSystemName + SPACE + systemEnvironment.operatingSystemVersion,
        JAVA_LABEL + systemEnvironment.javaVersion
    ).joinToString(NEW_LINE)

    private companion object {
        const val VERSION_LABEL = "Version: "
        const val OS_LABEL = "OS: "
        const val JAVA_LABEL = "Java: "
    }
}
