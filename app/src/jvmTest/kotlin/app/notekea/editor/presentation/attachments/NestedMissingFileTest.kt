package app.notekea.editor.presentation.attachments

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.EmbedFinder
import kotlin.test.Test

/** A missing file's card offers to locate it only where the open note itself embeds it. */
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
