package app.notekea.feature.editor.presentation.attachments

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.editor.domain.embeds.EmbedFinder
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class NestedMissingFileTest {
    @Test
    fun `a file missing inside an embedded note has no button to locate it`() = runComposeUiTest {
        val embed = EmbedFinder().embeds("![[gone.png]]").single()

        setContent {
            NotekeaTheme(false) {
                Column {
                    AttachmentBlock(AttachmentView.Missing(embed), {})
                    AttachmentBlock(AttachmentView.Missing(embed, false), {})
                }
            }
        }

        onAllNodesWithText("gone.png").assertCountEquals(2)
        onAllNodesWithText("Locate…").assertCountEquals(1)
    }
}
