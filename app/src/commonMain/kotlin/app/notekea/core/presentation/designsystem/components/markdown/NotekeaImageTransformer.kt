package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer

class NotekeaImageTransformer(private val painterOf: (String) -> Painter?) : ImageTransformer {
    @Composable
    override fun transform(link: String): ImageData? = painterOf(link)?.let {
        ImageData(it)
    }
}
