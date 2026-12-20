package app.notekea.shell.presentation.onboarding

/**
 * Whether the first-run welcome may show now, never over the splash or a vault still being read: it waits for the
 * startup's restore of the last vault and, with a vault open, for that vault's first scan.
 */
internal object OnboardingGate {
    fun isOpen(
        isShown: Boolean,
        isStarting: Boolean,
        openedVault: String?,
        loadedVault: String?
    ): Boolean =
        isShown &&
            !isStarting &&
            (openedVault == null || openedVault == loadedVault)
}
