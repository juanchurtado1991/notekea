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
    label = "Save in",
    root = "Vault root",
    newFolder = "New folder…",
    inside = "inside",
    name = "Folder name"
)

/** The words of a [NotekeaFolderPicker], in the language its screen speaks. */
data class NotekeaFolderLabels(
    val label: String,
    val root: String,
    val newFolder: String,
    val inside: String,
    val name: String
)

/**
 * The menu of where something goes, the one every folder choice uses: the vault's root ([root], written `""`) and then
 * [folders], each with its icon, [folder] checked (none when null).
 */
fun folderMenuOf(
    folder: String?,
    folders: List<String>,
    root: String,
    onChoose: (String) -> Unit
): List<NotekeaMenuItem> = (listOf("") + folders.filter { it.isNotEmpty() }).map { path ->
    NotekeaMenuItem(
        label = path.ifEmpty { root },
        onClick = { onChoose(path) },
        icon = NotekeaIcons.Folder,
        isChecked = path == folder
    )
}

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
    var isNaming by remember { mutableStateOf(value = false) }
    var name by remember { mutableStateOf(value = "") }
    var parent by remember { mutableStateOf(value = "") }
    val listed = if (folder in folders || isNaming) folders else folders + folder

    fun named(inside: String, typed: String) {
        parent = inside
        name = typed
        val path = listOf(inside, typed.trim()).filter { it.isNotEmpty() }
        onChoose(path.joinToString(separator = SEPARATOR))
    }

    val menu = folderMenuOf(
        folder = folder.takeUnless { isNaming },
        folders = listed,
        root = labels.root,
        onChoose = {
            isNaming = false
            onChoose(it)
        }
    ) + NotekeaMenuItem(
        label = labels.newFolder,
        onClick = {
            isNaming = true
            named(inside = folder.takeIf { it in folders }.orEmpty(), typed = "")
        },
        icon = NotekeaIcons.NewFolder,
        isChecked = isNaming
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Label(text = labels.label)

            NotekeaPopUpButton(
                choice = if (isNaming) labels.newFolder else folder.ifEmpty { labels.root },
                choices = menu,
                label = labels.label
            )
        }

        if (!isNaming) return@Column

        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaTextField(
                value = name,
                onValueChange = { named(inside = parent, typed = it) },
                modifier = Modifier.width(width = NAME_WIDTH_DP.dp),
                placeholder = labels.name
            )

            Label(text = labels.inside)

            NotekeaPopUpButton(
                choice = parent.ifEmpty { labels.root },
                choices = folderMenuOf(
                    folder = parent,
                    folders = folders,
                    root = labels.root,
                    onChoose = { named(inside = it, typed = name) }
                ),
                label = labels.inside
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Preview
@Composable
private fun NotekeaFolderPickerPreview() {
    NotekeaPreviewThemes {
        NotekeaFolderPicker(
            folder = "Nature",
            folders = PREVIEW_FOLDERS,
            labels = PREVIEW_LABELS,
            onChoose = {}
        )
    }
}
