package app.notekea.documents.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The read-only tab of the document at [path], read again when its [file] changes; [count] tells a repeated request for the same [passage] apart, so it
 * scrolls there again.
 */
@Composable
fun DocumentViewerScreen(
    vaultPath: String,
    path: RelativePath,
    file: NoteFile?,
    modifier: Modifier = Modifier,
    passage: IntRange? = null,
    count: Int = 0,
    viewModel: DocumentViewerViewModel = koinViewModel(
        viewModelStoreOwner = rememberShownOwner(vaultPath, path)
    ) { parametersOf(vaultPath, path) }
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel, passage, count) {
        passage?.let {
            viewModel.onIntent(
                DocumentViewerIntent.OnReveal(it, count)
            )
        }
    }

    LaunchedEffect(viewModel, file) {
        file?.let { viewModel.onIntent(DocumentViewerIntent.OnFileSeen(it)) }
    }

    DocumentViewerContent(state, viewModel::onIntent, modifier)
}

/**
 * The document's ViewModel lives only while its tab is on screen: its text and its pages, large, are let go with it,
 * and read again when the tab comes back.
 */
@Composable
private fun rememberShownOwner(vaultPath: String, path: RelativePath): ViewModelStoreOwner {
    val owner = remember(vaultPath, path) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }

    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }

    return owner
}

@Preview
@Composable
private fun DocumentViewerScreenPreview() {
    NotekeaPreviewThemes {
        DocumentViewerContent(
            DocumentViewerState("Report.pdf", DocumentFormat.PDF),
            {}
        )
    }
}
