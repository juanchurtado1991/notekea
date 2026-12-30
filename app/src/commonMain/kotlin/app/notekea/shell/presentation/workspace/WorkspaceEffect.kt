package app.notekea.shell.presentation.workspace

sealed interface WorkspaceEffect {
    data object FocusOutline : WorkspaceEffect

    data object FocusChat : WorkspaceEffect

    data object UnexpectedError : WorkspaceEffect
}
