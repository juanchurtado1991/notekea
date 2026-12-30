package app.notekea.shell.presentation.onboarding

data class OnboardingState(
    val isShown: Boolean = false,
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val isWaiting: Boolean = false
)
