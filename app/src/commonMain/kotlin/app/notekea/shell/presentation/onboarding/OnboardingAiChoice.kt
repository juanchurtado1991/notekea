package app.notekea.shell.presentation.onboarding

/** The model the AI step offers, the one this computer fits: its [name] ("Compact") and download [size] ("6.4 GB"). */
data class OnboardingAiChoice(
    val name: String,
    val size: String
)
