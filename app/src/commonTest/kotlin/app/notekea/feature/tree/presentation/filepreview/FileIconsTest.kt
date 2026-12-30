package app.notekea.feature.tree.presentation.filepreview

import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaIcons
import kotlin.test.Test
import kotlin.test.assertEquals

class FileIconsTest {
    @Test
    fun `pictures, sounds and videos have their own icon, whatever the case of the extension`() {
        assertEquals(
            listOf(
                NotekeaIcons.ImageFile,
                NotekeaIcons.MediaFile,
                NotekeaIcons.MediaFile,
                NotekeaIcons.OtherFile,
                NotekeaIcons.OtherFile
            ),
            listOf("a/Plate.PNG", "song.mp3", "Clip.MOV", "menu.pdf", "README").map {
                fileIconOf(RelativePath(it))
            }
        )
    }
}
