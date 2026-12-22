package app.notekea.chat.domain

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.answer.Answer
import app.notekea.chat.domain.answer.PropertyPassages
import app.notekea.chat.domain.answer.SumsChecked
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.ConversePrompt
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What the chat probe of 2026-11-11 found, each as the rule that fixes it: the reply's language, a sum written out,
 * the properties a question names, and a move into a folder.
 */
class ChatProbeRulesTest {
    @Test
    fun `the language is the message's, or the one it asks for by name`() {
        assertEquals(
            listOf("Spanish", "French", "English", "Spanish", "English", null),
            listOf(
                SpokenLanguage.of("quien es Ana y en que proyectos esta?"),
                SpokenLanguage.of("je voudrais savoir ce que j'ai écrit sur Lisbonne"),
                SpokenLanguage.of("How much water do the arepas need?"),
                SpokenLanguage.of("in spanish please"),
                SpokenLanguage.of("contestame en inglés"),
                SpokenLanguage.of("asdkjh qwe zzz")
            )
        )
    }

    @Test
    fun `the person's language is said at the end of the last message, and nothing when unknown`() {
        val messages = listOf(
            ChatMessage(ChatRole.SYSTEM, "Answer."),
            ChatMessage(ChatRole.USER, "Who is Ana?")
        )

        assertEquals(
            listOf("Who is Ana?\n\nWrite your reply in Spanish, every word of it.", "Who is Ana?"),
            listOf(
                messages.inLanguage("Spanish").last().text,
                messages.inLanguage(null).last().text
            )
        )
    }

    @Test
    fun `named notes moved with a folder but no target go into that folder`() {
        val notes = listOf(entry("Recipes/Pancakes.md"), entry("Archive/Old.md"))

        val moved = CheckPlanUseCase()(
            steps = listOf(
                PlannedStep(
                    ActionKind.MOVE,
                    mapOf(ActionField.FOLDER to "Archive"),
                    listOf("Pancakes")
                )
            ),
            notes = notes,
            openNote = null
        ) as app.notekea.core.domain.Outcome.Success

        val step = moved.value.single()

        assertEquals(
            listOf("Recipes/Pancakes.md") to "Archive",
            step.notes.map { it.value } to step.target?.value
        )
    }

    @Test
    fun `sums written out get their real result, and dates are left alone`() {
        assertEquals(
            listOf(
                "El presupuesto total es de 7050 (4500 + 300 + 2000 + 250).",
                "Spent 0 + 120 + 450 + 190 = 760.",
                "The kickoff, 3 (2026-10-21), is done."
            ),
            listOf(
                SumsChecked.corrected("El presupuesto total es de 9250 (4500 + 300 + 2000 + 250)."),
                SumsChecked.corrected("Spent 0 + 120 + 450 + 190 = 700."),
                SumsChecked.corrected("The kickoff, 3 (2026-10-21), is done.")
            )
        )
    }

    @Test
    fun `the properties of the notes a question names are passages to answer from`() {
        val launch = entry(
            "Projects/Notekea launch.md",
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        "owner",
                        PropertyValue.Text("Ana")
                    ),
                    NoteProperty(
                        "due",
                        PropertyValue.Text("2026-11-15")
                    )
                )
            )
        )

        val dune = entry(
            "Books/Dune.md",
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        "rating",
                        PropertyValue.Number("5")
                    )
                )
            )
        )

        val notes = listOf(launch, dune, entry("Recipes/Arepas.md"))

        assertEquals(
            listOf(
                listOf("Notekea launch — owner: Ana; due: 2026-11-15"),
                listOf("Dune — rating: 5"),
                emptyList()
            ),
            listOf(
                "who owns the Notekea launch?",
                "which books did I rate 5?",
                "how do I make arepas?"
            ).map { question ->
                PropertyPassages
                    .of(question = question, notes = notes, found = emptySet())
                    .map { it.text }
            }
        )
    }

    @Test
    fun `a move goes into a new folder, which it makes`() {
        val moved = CheckPlanUseCase()(
            steps = listOf(
                PlannedStep(
                    ActionKind.MOVE,
                    mapOf(ActionField.NOTE to "Pancakes", ActionField.TARGET to "Desayunos")
                )
            ),
            notes = listOf(entry("Recipes/Pancakes.md")),
            openNote = null
        ) as app.notekea.core.domain.Outcome.Success

        assertEquals(
            "desayunos",
            moved.value
                .single()
                .target
                ?.value
        )
    }

    @Test
    fun `the talk knows today's date`() {
        val talk = ConversePrompt.messages(
            "¿qué día es hoy?",
            emptyList(),
            null,
            "2026-11-11"
        )

        assertEquals(
            true,
            talk.first().text.endsWith("Today is 2026-11-11.")
        )
    }

    // Held-out 18 (2026-12-11): "send the budget table to luis by email" was answered "I did not understand it"; its
    // review: writing the message is still done, and a reminder is offered as a dated task, not a note to copy.
    @Test
    fun `the talk says what the app cannot do outside it, and offers what it can`() {
        val talk = ConversePrompt.messages(
            "send the budget table to luis by email",
            emptyList(),
            null
        )

        val said = talk.first().text

        assertEquals(
            listOf(true, true, true),
            listOf(
                "say plainly that Notekea cannot" in said,
                "asked to write a message or an email, write it" in said,
                "a task with a due date in place of a reminder" in said
            )
        )
    }
}
