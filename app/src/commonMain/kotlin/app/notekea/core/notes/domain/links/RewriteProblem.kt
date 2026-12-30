package app.notekea.core.notes.domain.links

sealed interface RewriteProblem {
    data object Changed : RewriteProblem

    data object ValueChanged : RewriteProblem

    data object NotWritten : RewriteProblem

    data object Unreadable : RewriteProblem
}
