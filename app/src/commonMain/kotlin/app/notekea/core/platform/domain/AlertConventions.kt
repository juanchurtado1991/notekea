package app.notekea.core.platform.domain

val PlatformConventions.stacksAlertButtons: Boolean
    get() = operatingSystem == OperatingSystem.MACOS
