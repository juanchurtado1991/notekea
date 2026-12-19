package app.notekea.chat.domain.skill

import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.understand.WorkKind

/**
 * The skills Notekea ships with: for a small model the shape of a task said plainly is worth more than a longer
 * prompt. A folder of the vault may add the person's own, or replace one of these by its name ([VaultGuide]).
 */
object BuiltInSkills {
    val all: List<Skill> = listOf(
        Skill(
            name = "comparison table",
            description = "compare two or more things read in the notes, side by side",
            instructions = "Read each thing to compare first, by its outline when it is long. Note, for each, " +
                "the same points with their passages. Write one Markdown table: a row a point, a column a " +
                "thing, each cell a few words taken from what you read. A point one of them does not " +
                "state gets \"not stated\", never a guess. End with one sentence on what differs most."
        ),
        Skill(
            name = "document summary",
            description = "summarize a long note or an attached document",
            instructions = "Look at its outline, then digest it with the request as the question, so it is " +
                "read to its end. Write the summary in its order: what it is and between whom, then a short " +
                "paragraph or a bullet for each part that matters, with its figures and dates as written, and " +
                "the tasks it gives, each with who does it. " +
                "Say what it does not cover only if it was asked. No opening line about what a summary is.",
            // "Resúmeme todas las notas de reuniones" was routed to write, and a note of it proposed (suite3 25); its
            // summary left out the Kickoff's tasks, Ana's and Luis's (suite3 25, fresh 20, batch 20o).
            isAnswer = true
        ),
        Skill(
            name = "study cards",
            description = "make question and answer cards to study a note",
            instructions = "Read the note. Make a card for each fact worth remembering: a question that has " +
                "one answer, and the answer in the note's own words, short. No card for what the note does " +
                "not say, and no two cards for one fact. Propose them with make_cards for that note.",
            // make_cards is a writing tool: "study cards of the folder Biology" went to organize, and wrote a note.
            work = WorkKind.WRITE,
            // Offered to any writing, the E4B added cards nobody asked for after a step made twice (dogfood 2026-12).
            tools = setOf(ChangeTools.makeCards.name)
        ),
        chart(
            name = "flowchart",
            description = "draw a chart of steps: a flowchart, a process or how something works, or a mind map " +
                "(a centre with its branches)",
            instructions = "Find the steps first, in the notes or in what the request says. Write each arrow " +
                "from one step to the next; a decision is a step ending with ?, with one arrow for each " +
                "answer. A mind map is an arrow from its centre to each branch. Propose it with make_chart."
        ),
        // Apart from the steps: with both in one skill, the E4B drew a FODA as arrows (the third held-out batch,
        // 2026-12-10).
        chart(
            name = "grouped chart",
            description = "draw ideas grouped by kind in a chart: a SWOT or FODA, pros and cons",
            // Held-out 7 (batches 13 to 15, 2026-12-12): "hazme un foda de lo de la cocina" was answered not found,
            // the 12B looking for strengths written in the notes. The sorting is the chart's work.
            instructions = "The ideas are the facts written in the notes the request is about, or what it " +
                "says; leave out notes on other subjects. Sort each fact that fits under its kind yourself, even " +
                "when no note names the kinds; never add a fact the notes do not give, and leave a kind out if " +
                "nothing fits it. Write a heading for each kind (## Strengths, ## Fortalezas) and its ideas " +
                "under it, a line each, with no arrow. Propose it with make_chart."
        ),
        // Held-out 20 on batch 9 (2026-12-12): a call still to come ("make a note for my call w marta tomorrow",
        // then "agenda: ...") was routed here with no rough notes, and the sections below were filled from other
        // meetings and invented: written only from the request's notes. Its description stays as it was: worded for
        // a meeting held, it drew a recipe's rewrite and cost the pool a task (batches 12 to 14). With no notes at
        // all, still filled from others in batch 17, the note is made from its template and nothing written in it.
        Skill(
            name = "meeting notes",
            description = "turn rough notes of a meeting into tidy ones",
            instructions = "The rough notes are the ones the request writes or names. Read them and write: the " +
                "date and who was there, if written; Decisions, one a line; Tasks, as open tasks with who does " +
                "each and its date when one is said (ask date for a day named as a phrase); Open questions. Keep " +
                "every name and figure as written and leave out a section that would be empty. Nothing comes " +
                "from other notes. When the request writes or names none (a meeting still to come), write " +
                "nothing in it: make the note it asks with create_note, from the template it names."
        )
    )

    // A chart's skill: only make_chart offered, as offered to any writing the E4B drew charts nobody asked for after
    // a step made twice (dogfood 2026-12). A chart's turn makes no new note: "mejora el gráfico" also wrote one of
    // the ideas added (the user suite, 2026-12-08); its appends only put the chart in a note.
    private fun chart(name: String, description: String, instructions: String) = Skill(
        name = name,
        description = description,
        instructions = instructions,
        work = WorkKind.WRITE,
        tools = setOf(ChangeTools.makeChart.name),
        instead = setOf(
            ChangeTools.writeNote.name,
            ChangeTools.notesFromText.name,
            ChangeTools.createNote.name,
            ChangeTools.changeLine.name,
            ChangeTools.rewriteNote.name
        ),
        appends = Regex(pattern = "!\\[\\[[^\\]]+]]")
    )
}
