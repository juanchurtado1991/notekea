package app.notekea.shell.presentation.onboarding

/** The model the AI step offers: its [name] ("Compact") and download [size] ("6.4 GB"), the one this computer fits. */
data class OnboardingAiChoice(
    val name: String,
    val size: String
)
