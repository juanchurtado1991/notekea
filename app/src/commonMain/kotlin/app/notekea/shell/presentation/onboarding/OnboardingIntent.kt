package app.notekea.shell.presentation.onboarding

sealed interface OnboardingIntent {
    data object OnContinue : OnboardingIntent

    data object OnBack : OnboardingIntent

    data object OnWait : OnboardingIntent

    data object OnWaitEnd : OnboardingIntent

    data object OnVaultOpened : OnboardingIntent

    data object OnFinish : OnboardingIntent
}
