package app.notekea.shell.presentation.workspace

sealed interface WorkspaceEffect {
    data object FocusOutline : WorkspaceEffect

    data object FocusChat : WorkspaceEffect

    /** Restoring or saving the tabs failed unexpectedly. */
    data object UnexpectedError : WorkspaceEffect
}
