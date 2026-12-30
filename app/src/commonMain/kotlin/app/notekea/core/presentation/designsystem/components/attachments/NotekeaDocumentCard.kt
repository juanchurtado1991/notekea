package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

private const val PAGE_WIDTH_DP = 72
private const val PAGE_RATIO = 3f / 4f

/** A PDF in a note: a picture of its first [page] beside its [name] and [hint]; a click opens it. */
@Composable
fun NotekeaDocumentCard(
    name: String,
    hint: String,
    page: ImageBitmap,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    NotekeaMediaCard(
        name,
        hint,
        hint,
        onOpen,
        modifier
    ) {
        Image(
            page,
            null,
            Modifier
                .width(width = PAGE_WIDTH_DP.dp)
                .aspectRatio(ratio = PAGE_RATIO)
                .clip(shape = MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter
        )
    }
}
