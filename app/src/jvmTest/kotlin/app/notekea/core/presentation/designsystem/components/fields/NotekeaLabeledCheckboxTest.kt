package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

/** A checkbox with its text beside it is one thing to click and to read. */
@OptIn(ExperimentalTestApi::class)
class NotekeaLabeledCheckboxTest {
    @Test
    fun `its text ticks it, and it is read once, as a checkbox with its state`() = runComposeUiTest {
        var isChecked by mutableStateOf(false)

        setContent {
            NotekeaTheme(false) {
                NotekeaLabeledCheckbox(isChecked, { isChecked = !isChecked }, LABEL, supportingText = SITE)
            }
        }

        onNodeWithText(LABEL, useUnmergedTree = true).performClick()

        val read = onNode(isRoot()).fetchSemanticsNode().children.map { node ->
            listOf(
                node.config.getOrNull(SemanticsProperties.Role),
                node.config.getOrNull(SemanticsProperties.StateDescription),
                node.config.getOrNull(SemanticsProperties.Text)?.map { it.text },
                node.config.getOrNull(SemanticsProperties.ContentDescription)
            )
        }

        assertEquals(listOf(listOf(Role.Checkbox, "checked", listOf(LABEL, SITE), null)), read)
        onNode(hasStateDescription("checked")).performClick()
        assertEquals(false, isChecked)
    }

    @Test
    fun `a long text takes two lines, with what leads beside the first and what is under it in line`() =
        runComposeUiTest {
            setContent {
                NotekeaTheme(false) {
                    NotekeaLabeledCheckbox(false, {}, "$LABEL ".repeat(20), Modifier.width(200.dp), SITE) {
                        Box(Modifier.size(18.dp).testTag(LEADING))
                    }
                }
            }

            val label = onNodeWithText(LABEL, substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val site = onNodeWithText(SITE, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val leading = onNodeWithTag(LEADING, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val lineHeight = (label.bottom - label.top) / 2
            val offset = (leading.top + leading.bottom) / 2 - (label.top + lineHeight / 2)

            assertEquals(listOf(label.left, true), listOf(site.left, abs(offset.value) <= 1f))
            assertEquals(20f, lineHeight.value, 1f)
        }

    private companion object {
        const val LABEL = "Tomaten unter Glas"
        const val SITE = "garten.example"
        const val LEADING = "leading"
    }
}
