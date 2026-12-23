package app.notekea.documents.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import androidx.lifecycle.viewModelScope
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeFileOpener
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.documents.domain.CountingPdfPages
import app.notekea.tree.presentation.view.VaultScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.isActive
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals

/** The documents of an open vault, rendered headless: only the one on screen is kept in memory. */
class DocumentViewerScreenTest {
    private val opened = mutableListOf<DocumentViewerViewModel>()

    private val koin = koinApplication {
        modules(
            module {
                viewModel { parameters ->
                    DocumentViewerViewModel(
                        parameters.get(),
                        parameters.get(),
                        NeverRead,
                        CountingPdfPages(),
                        FakeFileOpener(),
                        FakeAppDispatchers(Dispatchers.Unconfined)
                    ).also { opened += it }
                }
            }
        )
    }

    // Each document opened kept its whole text until the vault closed.
    @Test
    fun `a document that leaves the screen leaves nothing alive while the vault stays open`() {
        var shown by mutableStateOf<RelativePath?>(null)
        val alive = mutableListOf<Int>()

        UiThread.run {
            ImageComposeScene(width = SIZE, height = SIZE) {
                KoinIsolatedContext(koin) {
                    NotekeaTheme {
                        VaultScope(VAULT, WindowCloseGuard()) {
                            shown?.let { DocumentViewerScreen(VAULT, it, null) }
                        }
                    }
                }
            }.use { scene ->
                listOf("One.pdf", "Two.pdf", "Three.pdf", null).forEachIndexed { frame, name ->
                    shown = name?.let { RelativePath(it) }
                    scene.render(frame.toLong())
                    alive += opened.count { it.viewModelScope.isActive }
                }
            }
        }

        assertEquals(3 to listOf(1, 1, 1, 0), opened.size to alive)
    }

    private object NeverRead : DocumentReader {
        override suspend fun read(
            vaultPath: String,
            path: RelativePath,
            format: DocumentFormat?
        ): Outcome<DocumentText, DocumentError> = awaitCancellation()
    }

    private companion object {
        const val SIZE = 400
        const val VAULT = "/home/ana/Notes"
    }
}
