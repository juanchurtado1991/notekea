package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.time.ElapsedTime
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.vault.domain.RecentVaultStatus
import app.notekea.vault.domain.Vault

/** Sample values shared by the welcome flow's previews, so every preview shows the same believable vaults. */
internal object WelcomePreviewData {
    private const val ARCHIVE_MONTHS = 3
    private const val ARCHIVE_PATH = "/home/ana/Old/Archive"
    private const val DOCUMENTS_PATH = "/home/ana/Documents"
    private const val NEW_VAULT_NAME = "My Notes"
    private const val NOTES_PATH = "/home/ana/Notes"
    private const val RECENT_DAYS = 2
    private const val WORK_PATH = "/home/ana/Work/Obsidian"

    val platformConventions = PreviewPlatformConventions.linux

    val openedVault = Vault.fromPath(NOTES_PATH)

    val recentVaults = listOf(
        RecentVaultStatus(
            Vault.fromPath(NOTES_PATH),
            ElapsedTime.Days(RECENT_DAYS),
            false
        ),
        RecentVaultStatus(
            Vault.fromPath(WORK_PATH),
            ElapsedTime.Weeks(1),
            false
        ),
        RecentVaultStatus(
            Vault.fromPath(ARCHIVE_PATH),
            ElapsedTime.Months(ARCHIVE_MONTHS),
            true
        )
    )

    val newVaultForm = NewVaultForm(NEW_VAULT_NAME, DOCUMENTS_PATH)

    val importForm = ImportVaultForm(
        "https://github.com/ana/notes.git",
        "",
        "notes",
        DOCUMENTS_PATH
    )

    fun state(): WelcomeState = WelcomeState(
        platformConventions,
        false
    )
}
