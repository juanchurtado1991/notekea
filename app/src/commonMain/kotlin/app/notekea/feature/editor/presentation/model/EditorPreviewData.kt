package app.notekea.feature.editor.presentation.model

import androidx.compose.foundation.text.input.TextFieldState
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalMoment
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.feature.editor.domain.note.NoteStats
import app.notekea.feature.editor.presentation.noteinfo.NoteInfo

internal object EditorPreviewData {
    private const val BODY = "# Arepas\n\n## Ingredients\n\n- 2 cups of **pre-cooked** corn flour\n" +
        "- 1 teaspoon of salt #shopping\n\nServe with [[Café con leche]].\n"

    val CORN_MATCH = BODY.indexOf(string = "corn").let {
        it until it + "corn".length
    }

    val platformConventions = PreviewPlatformConventions.linux

    val path = RelativePath("Recipes/Arepas.md")

    val typedProperties = FrontmatterContent.Properties(
        listOf(
            NoteProperty("tags", PropertyValue.Items(listOf("recipe", "venezuelan"))),
            NoteProperty("status", PropertyValue.Text("Tested")),
            NoteProperty("servings", PropertyValue.Number("4")),
            NoteProperty("favorite", PropertyValue.Checkbox(true)),
            NoteProperty("cooked", PropertyValue.Date(CalendarDate(2026, 10, 27)))
        )
    )

    fun buffer(): TextFieldState = TextFieldState(BODY)

    val outline = OutlineFinder().headings(BODY)

    val info = NoteInfo(
        NoteStats(412, 3, 2, 5, 2),
        LocalMoment(
            CalendarDate(2026, 10, 12),
            9,
            30
        ),
        LocalMoment(
            CalendarDate(2026, 10, 27),
            10,
            42
        )
    )

    fun state(): EditorState = EditorState(path, outline = outline)
}
