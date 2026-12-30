package app.notekea.core.platform.domain

object ProjectPages {
    private const val REPOSITORY = "juanchurtado1991/notekea"

    const val HOME = "https://github.com/$REPOSITORY"
    const val NEWEST_RELEASE = "$HOME/releases/latest"
    const val NEWEST_RELEASE_API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
    const val CRASH_FORM = "$HOME/issues/new?template=crash_report.yml"
    const val PROBLEM_FORM = "$HOME/issues/new?template=bug_report.yml"
    const val PRIVACY = "$HOME/blob/main/PRIVACY.md"
}
