package app.notekea.shell.presentation.onboarding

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
