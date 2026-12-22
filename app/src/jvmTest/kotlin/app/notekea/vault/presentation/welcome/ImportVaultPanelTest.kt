package app.notekea.vault.presentation.welcome

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.vault.domain.VaultError
import kotlin.test.Test
import kotlin.test.assertEquals

/** The welcome screen's import panel (the developer's choice of 2026-11-14): each problem under its own field. */
@OptIn(ExperimentalTestApi::class)
class ImportVaultPanelTest {
    @Test
    fun `every problem of an import has a field of the panel to be said under`() {
        assertEquals(
            listOf(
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
                VaultError.RepositoryFailed("x"),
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
            listOf<Any>(
                intents,
                onAllNodesWithText("Bringing the repository…").fetchSemanticsNodes().size
            )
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

        assertEquals(
            true,
            problem > token && problem < name
        )
    }

    private companion object {
        const val PATH = "/home/ana/Documents/notes"
    }
}
