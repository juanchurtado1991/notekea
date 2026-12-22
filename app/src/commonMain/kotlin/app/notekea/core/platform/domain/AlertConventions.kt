package app.notekea.core.platform.domain

/**
 * macOS alerts stack their buttons, the safe one under the action; Windows and Linux keep a row in
 * [PlatformConventions.dialogButtonOrder].
 */
val PlatformConventions.stacksAlertButtons: Boolean
    get() = operatingSystem == OperatingSystem.MACOS
