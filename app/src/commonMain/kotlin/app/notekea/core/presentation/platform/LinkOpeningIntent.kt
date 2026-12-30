package app.notekea.core.presentation.platform

sealed interface LinkOpeningIntent {
    data class OnOpen(val address: String) : LinkOpeningIntent

    data object OnConfirm : LinkOpeningIntent

    data object OnCancel : LinkOpeningIntent

    data object OnProblemDismiss : LinkOpeningIntent
}
