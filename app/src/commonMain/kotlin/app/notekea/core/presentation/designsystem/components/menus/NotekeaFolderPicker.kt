package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val NAME_WIDTH_DP = 160
private const val SEPARATOR = "/"
private val PREVIEW_FOLDERS = listOf("Nature", "Nature/Birds", "Recipes")

private val PREVIEW_LABELS = NotekeaFolderLabels(
    "Save in",
    "Vault root",
    "New folder…",
    "inside",
    "Folder name"
)

/**
 * Where a new note goes: [NotekeaFolderLabels.label] and the folder as a pop-up of the root and [folders], then "New
 * folder…", which asks the new folder's name and the folder it goes inside. [onChoose] gets the folder chosen, or the
 * new one's path as it is typed; a folder not in [folders] yet, as one a plan creates, is listed all the same.
 */
@Composable
fun NotekeaFolderPicker(
    folder: String,
    folders: List<String>,
    labels: NotekeaFolderLabels,
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isNaming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var parent by remember { mutableStateOf("") }
    val listed = if (folder in folders || isNaming) folders else folders + folder

    fun named(inside: String, typed: String) {
        parent = inside
        name = typed
        val path = listOf(inside, typed.trim()).filter { it.isNotEmpty() }
        onChoose(path.joinToString(SEPARATOR))
    }

    fun chosen(path: String) {
        isNaming = false
        onChoose(path)
    }

    fun startNaming() {
        isNaming = true

        named(
            folder
                .takeIf {
                    it in folders
                }.orEmpty(),
            ""
        )
    }

    val menu = folderMenuOf(
        folder = folder.takeUnless { isNaming },
        folders = listed,
        root = labels.root,
        onChoose = { chosen(it) }
    ) + NotekeaMenuItem(
        labels.newFolder,
        { startNaming() },
        NotekeaIcons.NewFolder,
        isChecked = isNaming
    )

    Column(
        modifier,
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Label(labels.label)
            val choice = if (isNaming) labels.newFolder else folder.ifEmpty { labels.root }
            NotekeaPopUpButton(choice, menu, labels.label)
        }

        if (!isNaming) return@Column

        Row(
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaTextField(
                name,
                { named(parent, it) },
                Modifier.width(NAME_WIDTH_DP.dp),
                labels.name
            )

            Label(labels.inside)

            NotekeaPopUpButton(
                parent.ifEmpty { labels.root },
                folderMenuOf(
                    folder = parent,
                    folders = folders,
                    root = labels.root,
                    onChoose = { named(it, name) }
                ),
                labels.inside
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Preview
@Composable
private fun NotekeaFolderPickerPreview() {
    NotekeaPreviewThemes {
        NotekeaFolderPicker(
            "Nature",
            PREVIEW_FOLDERS,
            PREVIEW_LABELS,
            {}
        )
    }
}
