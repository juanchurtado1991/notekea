package app.notekea.feature.editor.presentation.attachments

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.feature.editor.domain.embeds.EmbedProblem
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.reading.ReadingSegment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class EditorAttachmentsTest : EditorAttachmentsTestBase() {
    @Test
    fun `an embedded note the disk refuses is not called missing, and one failed reading does not stop the next`() =
        runViewModelTest(::viewModel) {
            val soup = RelativePath("Recipes/Soup.md")
            fixture.putOnDisk(soup, "Hot.")
            fixture.attachmentStore.unreadable += soup
            open("![[Soup]]\n")
            val refused = viewModel.state.value.attachments
                .filterIsInstance<AttachmentView.Notice>()

            fixture.attachmentStore.failure = IllegalStateException("broken")
            type("![[Soup]]\n\nOne")
            fixture.attachmentStore.failure = null
            fixture.attachmentStore.unreadable -= soup
            fixture.attachmentStore.contents[soup] = "Hot.".encodeToByteArray()
            type("![[Soup]]\n\nTwo")
            val read = viewModel.state.value.attachments
                .filterIsInstance<AttachmentView.Note>()

            assertEquals(listOf(EmbedProblem.READ_FAILED) to 1, refused.map { it.problem } to read.size)
        }

    @Test
    fun `a reading that breaks is not told as a note not saved, and is forgotten once it is read`() =
        runViewModelTest(::viewModel) {
            open("![[menu.pdf]]\n")
            val soup = RelativePath("Recipes/Soup.md")
            fixture.putOnDisk(soup, "Hot.")
            fixture.attachmentStore.failure = IllegalStateException("broken")
            type("![[Soup]]\n")
            val broken = viewModel.state.value
            fixture.attachmentStore.failure = null
            type("![[menu.pdf]]\n\nMore")
            val mended = viewModel.state.value

            assertEquals(
                listOf(null, true, null, false),
                listOf(broken.saveError, broken.hasReadingFailed, mended.saveError, mended.hasReadingFailed)
            )
        }

    @Test
    fun `a listing that fails keeps the last one, so the files already found stay found`() =
        runViewModelTest(::viewModel) {
            open("![[menu.pdf]]\n")
            fixture.scanner.failure = NotesError.PermissionDenied(VAULT)

            type("![[menu.pdf]]\n![[gone.png]]\n")

            assertEquals(
                listOf("Recipes/menu.pdf", null),
                viewModel.state.value.attachments
                    .map { (it as? AttachmentView.File)?.path?.value }
            )
        }

    @Test
    fun `embedded files are found, images read, other files shown as files and missing ones as missing`() =
        runViewModelTest(::viewModel) {
            open("![[plate.png|300]]\nSee ![[menu.pdf]].\n![[broken.png]]\n![[gone.png]]\n")

            assertEquals(
                listOf(
                    Triple("attachments/plate.png", AttachmentKind.IMAGE, true),
                    Triple("Recipes/menu.pdf", AttachmentKind.OTHER, false),
                    Triple("attachments/broken.png", AttachmentKind.IMAGE, false),
                    null
                ),
                viewModel
                    .state
                    .value
                    .attachments
                    .map { view ->
                        (view as? AttachmentView.File)?.let {
                            Triple(it.path.value, it.kind, it.image != null)
                        }
                    }
            )

            assertIs<AttachmentView.Missing>(
                viewModel.state.value.attachments
                    .last()
            )

            assertEquals(
                300,
                viewModel.state.value.attachments
                    .first()
                    .embed.width
            )
        }

    @Test
    fun `an embedded video is found, to play, and nothing else is`() = runViewModelTest(::viewModel) {
        open("![[Arepas.mp4]]\n![[menu.pdf]]\n")

        assertEquals(
            listOf(AttachmentKind.VIDEO to "attachments/Arepas.mp4", AttachmentKind.OTHER to "Recipes/menu.pdf"),
            viewModel.state.value.attachments
                .filterIsInstance<AttachmentView.File>()
                .map { it.kind to it.path.value }
        )
    }

    @Test
    fun `a YouTube video embedded with its title is a video card, a plain link or another site is not`() =
        runViewModelTest(::viewModel) {
            open(
                "![Cómo hacer arepas](https://youtu.be/dQw4w9WgXcQ)\n" +
                    "See https://www.youtube.com/watch?v=dQw4w9WgXcQ\n![](https://example.com/video)\n"
            )

            val video = assertIs<AttachmentView.YouTube>(
                viewModel.state.value.attachments
                    .single()
            )

            assertEquals(VIDEO_ID to "Cómo hacer arepas", video.id to video.embed.label)
        }

    @Test
    fun `a YouTube picture stays decoded while its note is shown, and is let go once another note is`() =
        runViewModelTest(::viewModel) {
            fixture.youTube.pictures[VIDEO_ID] = png
            open("![Arepas](https://youtu.be/$VIDEO_ID)\n")
            fixture.store.texts[PLAIN] = "No videos here.\n"
            fixture.scanner.addNote(file(PLAIN.value))
            send(EditorIntent.OnOpen(PLAIN))
            send(EditorIntent.OnOpen(NOTE))

            assertEquals(listOf(VIDEO_ID, VIDEO_ID), fixture.youTube.read)
        }

    @Test
    fun `a picture stays decoded while its note is shown, and is let go once another note is`() =
        runViewModelTest(::viewModel) {
            val plate = RelativePath("attachments/plate.png")
            open("![[plate.png]]\n")
            fixture.store.texts[PLAIN] = "No pictures here.\n"
            fixture.scanner.addNote(file(PLAIN.value))
            send(EditorIntent.OnOpen(PLAIN))
            send(EditorIntent.OnOpen(NOTE))

            assertEquals(2, fixture.attachmentStore.reads.count { it == plate })
        }

    @Test
    fun `an embedded note shows its text or one section, a missing note or the note itself says why`() =
        runViewModelTest(::viewModel) {
            fixture.attachmentStore.contents[RelativePath("Shopping.md")] =
                "---\ntags: [a]\n---\n# Shopping\n\n## Dairy\n\nCheese".encodeToByteArray()

            fixture.attachmentStore.contents[NOTE] = "".encodeToByteArray()

            open(
                listOf(
                    "Shopping",
                    "Gone",
                    "Arepas",
                    "Shopping#Dairy",
                    "Shopping#Fish",
                    "plate.png"
                ).joinToString("") { "![[$it]]\n" }
            )

            assertEquals(
                listOf(
                    Triple("Shopping", null, "# Shopping\n\n## Dairy\n\nCheese"),
                    Triple("Gone", EmbedProblem.MISSING_NOTE, null),
                    Triple("Arepas", EmbedProblem.CIRCULAR, null),
                    Triple("Shopping#Dairy", null, "## Dairy\n\nCheese"),
                    Triple("Shopping#Fish", EmbedProblem.MISSING_SECTION, null),
                    Triple("plate.png", null, null)
                ),
                viewModel
                    .state
                    .value
                    .attachments
                    .map { Triple(it.embed.target, problemOf(it), textOf(it)) }
            )

            assertEquals(
                listOf(
                    "Shopping",
                    "Gone",
                    "Arepas",
                    "Shopping#Dairy",
                    "Shopping#Fish",
                    "plate.png"
                ),
                ReadingSegment
                    .of(
                        text = viewModel.buffer.text.toString(),
                        attachments = viewModel.state.value.attachments
                    ).filterIsInstance<ReadingSegment.Attachment>()
                    .map { it.view.embed.target }
            )
        }

    @Test
    fun `embedded notes show their own embeds three notes deep, and stop at a circle or deeper`() =
        runViewModelTest(::viewModel) {
            mapOf(
                "One.md" to "One text\n![[Two]]\n![[plate.png]]",
                "Two.md" to "Two text\n![[Three]]\n![[One]]",
                "Three.md" to "Three text\n![[Four]]",
                "Four.md" to "Four text"
            ).forEach { (name, text) ->
                fixture.attachmentStore.contents[RelativePath(name)] =
                    text.encodeToByteArray()
            }

            open("![[One]]\n")

            val one = viewModel.state.value.attachments
                .single() as AttachmentView.Note

            val two = one.nested.first() as AttachmentView.Note
            val three = two.nested.first() as AttachmentView.Note

            assertEquals(
                listOf(
                    listOf("Two" to null, "plate.png" to null),
                    listOf("Three" to null, "One" to EmbedProblem.CIRCULAR),
                    listOf("Four" to EmbedProblem.TOO_DEEP)
                ),
                listOf(one, two, three).map { view ->
                    view.nested.map {
                        it.embed.target to problemOf(it)
                    }
                }
            )
        }

    @Test
    fun `a missing file can be located in the open note, never inside an embedded one`() =
        runViewModelTest(::viewModel) {
            fixture.attachmentStore.contents[RelativePath("One.md")] = "![[gone.png]]".encodeToByteArray()
            open("![[gone.png]]\n![[One]]\n")

            val (own, note) = viewModel.state.value.attachments
            val nested = (note as AttachmentView.Note).nested.single()

            assertEquals(listOf(true, false), listOf(own, nested).map { (it as AttachmentView.Missing).isLocatable })
        }

    @Test
    fun `an embedded note added outside Notekea is found once the text changes`() = runViewModelTest(::viewModel) {
        open("![[Later]]\n")

        fixture.attachmentStore.contents[RelativePath("Later.md")] =
            "Now here".encodeToByteArray()

        type("![[Later]]\nMore\n")

        assertEquals(
            "Now here",
            textOf(
                viewModel.state.value.attachments
                    .single()
            )
        )
    }

    @Test
    fun `an embedded note moved outside Notekea is found where it went`() = runViewModelTest(::viewModel) {
        val moved = RelativePath("New/Later.md")

        fixture.attachmentStore.contents[RelativePath("Old/Later.md")] =
            "Here".encodeToByteArray()

        open("![[Later]]\n")

        fixture.attachmentStore.contents.remove(RelativePath("Old/Later.md"))

        fixture.attachmentStore.contents[moved] = "Here".encodeToByteArray()

        type("![[Later]]\nMore\n")

        assertEquals(
            moved,
            (
                viewModel.state.value.attachments
                    .single() as AttachmentView.Note
            ).path
        )
    }

    @Test
    fun `the vault tells a file from a note, and only what it does not have goes by its name`() =
        runViewModelTest(::viewModel) {
            listOf("Release 1.2.md", "Node.js.md", "bag.zip", "LICENSE").forEach {
                fixture.attachmentStore.contents[RelativePath(it)] = it.encodeToByteArray()
            }

            open(
                listOf("Release 1.2", "Node.js", "bag.zip", "LICENSE", "Release 1.3", "menu.zip")
                    .joinToString("") { "![[$it]]\n" }
            )

            assertEquals(
                listOf<Any>("Release 1.2.md", "Node.js.md", "bag.zip", "LICENSE", EmbedProblem.MISSING_NOTE, "missing"),
                viewModel.state.value.attachments.map {
                    when (it) {
                        is AttachmentView.Note -> it.text
                        is AttachmentView.File -> it.path.value
                        is AttachmentView.Notice -> it.problem
                        is AttachmentView.Missing -> "missing"
                        is AttachmentView.YouTube -> it.id
                    }
                }
            )
        }

    private fun problemOf(view: AttachmentView) = (view as? AttachmentView.Notice)?.problem

    private fun textOf(view: AttachmentView) = (view as? AttachmentView.Note)?.text
}
