package com.testbuddy.app

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.nio.file.Path

@Composable
internal fun TestDataCard(
    appName: String,
    folders: List<String>,
    dataFolder: Path,
    openDataHint: String?
) {
    val texts = LocalTesterTexts.current

    Card {
        SectionLabel(texts.testData)

        folders.forEach { name ->
            Text(texts.freshCopyOf(name), fontSize = 12.sp)

            SelectionContainer {
                Text(
                    dataFolder.resolve(name).toString(),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Text(
            openDataHint ?: texts.openDataHint(appName),
            fontSize = 11.sp,
            color = AutoTestColors.Muted
        )
    }
}
