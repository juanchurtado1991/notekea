package app.notekea.feature.vault.presentation.welcome

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.vault.domain.VaultError
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class VaultErrorMessageTest {
    @Test
    fun `each way an import fails says what happened and what to do`() = runComposeUiTest {
        val errors = listOf(
            VaultError.RepositoryBadAddress,
            VaultError.RepositoryRefused,
            VaultError.RepositoryOffline,
            VaultError.RepositoryNotFound,
            VaultError.RepositoryFailed("not a repository"),
            VaultError.RepositoryNotSecure,
            VaultError.RepositorySameNames(listOf("Ideas.md", "ideas.md")),
            VaultError.RepositoryBusy,
            VaultError.RepositoryFilesBlocked("AccessDeniedException: Plan.md"),
            VaultError.RepositoryFolderUnreadable("Trips"),
            VaultError.RepositoryNotesGone,
            VaultError.RepositoryNoBranch,
            VaultError.RepositoryBranchTaken("draft", "main"),
            VaultError.RepositoryOpenTwice,
            VaultError.RepositoryLongNames(listOf("Trip.md"))
        )

        setContent {
            NotekeaTheme(false) {
                Column {
                    errors.forEach {
                        Text(vaultErrorMessage(it, PreviewPlatformConventions.linux))
                    }
                }
            }
        }

        assertEquals(
            List(errors.size) { 1 },
            listOf(
                "HTTPS address",
                "refused the token",
                "could not be reached",
                "no repository at that address",
                "could not be brought",
                "date and time",
                "Ideas.md, ideas.md",
                "are in use",
                "could not read or save a file",
                "folder “Trips” cannot be read",
                "Several files are missing",
                "is not on any branch",
                "on the branch “draft” and also has another one called “main”",
                "Another open Notekea",
                "too long for this computer: Trip.md"
            ).map {
                onAllNodesWithText(it, true).fetchSemanticsNodes().size
            }
        )
    }
}
