package app.notekea.feature.vault.presentation.welcome

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.vault.domain.VaultError
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ImportVaultPanelTest {
    @Test
    fun `every problem of an import has a field of the panel to be said under`() {
        assertEquals(
            listOf(
                ImportProblemPlace.ADDRESS,
                ImportProblemPlace.ADDRESS,
                ImportProblemPlace.ADDRESS,
                ImportProblemPlace.ADDRESS,
                ImportProblemPlace.TOKEN,
                ImportProblemPlace.NAME,
                ImportProblemPlace.NAME,
                ImportProblemPlace.LOCATION,
                ImportProblemPlace.LOCATION,
                ImportProblemPlace.LOCATION,
                null
            ),
            listOf(
                VaultError.RepositoryBadAddress,
                VaultError.RepositoryOffline,
                VaultError.RepositoryNotFound,
                VaultError.RepositoryFailed("not a repository"),
                VaultError.RepositoryRefused,
                VaultError.InvalidName,
                VaultError.FolderAlreadyExists(PATH),
                VaultError.CreationFailed(PATH),
                VaultError.FolderMissing(PATH),
                VaultError.PermissionDenied(PATH),
                null
            ).map { ImportProblemPlace.of(it) }
        )
    }

    @Test
    fun `while it imports, Import waits and Cancel still stops it`() = runComposeUiTest {
        val intents = mutableListOf<WelcomeIntent>()

        setContent {
            NotekeaTheme(false) {
                ImportVaultPanel(
                    WelcomePreviewData.importForm,
                    WelcomePreviewData.platformConventions,
                    { intents += it },
                    null,
                    true
                )
            }
        }

        onNodeWithText("Import").performClick()
        onNodeWithText("Cancel").performClick()
        waitForIdle()

        assertEquals(
            listOf<Any>(listOf(WelcomeIntent.OnImportCancel), 1),
            listOf<Any>(intents, onAllNodesWithText("Bringing the repository…").fetchSemanticsNodes().size)
        )
    }

    @Test
    fun `a refused token is said under the token, not in a banner`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                ImportVaultPanel(
                    WelcomePreviewData.importForm,
                    WelcomePreviewData.platformConventions,
                    {},
                    VaultError.RepositoryRefused
                )
            }
        }

        val token = onNodeWithText("Token").fetchSemanticsNode().boundsInRoot.top

        val name = onNodeWithText("Folder name").fetchSemanticsNode().boundsInRoot.top

        val problem = onNodeWithText("refused the token", true)
            .fetchSemanticsNode()
            .boundsInRoot
            .top

        assertEquals(true, problem > token && problem < name)
    }

    @Test
    fun `what Git said of an import that failed waits folded under its problem`() =
        detailsWaitFolded(VaultError.RepositoryFailed("bad pack header"), "bad pack header")

    @Test
    fun `the file that stopped an import waits folded under its problem`() =
        detailsWaitFolded(VaultError.RepositoryFilesBlocked("Plan.md"), "Plan.md")

    private fun detailsWaitFolded(error: VaultError, details: String) = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                ImportVaultPanel(
                    WelcomePreviewData.importForm,
                    WelcomePreviewData.platformConventions,
                    {},
                    error
                )
            }
        }

        val folded = onAllNodesWithText(details).fetchSemanticsNodes().size
        onNodeWithText("Technical details").performClick()
        waitForIdle()

        assertEquals(0 to 1, folded to onAllNodesWithText(details).fetchSemanticsNodes().size)
    }

    private companion object {
        const val PATH = "/home/ana/Documents/notes"
    }
}
