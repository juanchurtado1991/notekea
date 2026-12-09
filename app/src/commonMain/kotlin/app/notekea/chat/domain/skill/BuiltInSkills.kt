package app.notekea.chat.domain.skill

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.tool.change.ChangeTools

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
                "paragraph or a bullet for each part that matters, with its figures and dates as written. " +
                "Say what it does not cover only if it was asked. No opening line about what a summary is."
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
        Skill(
            name = "flowchart",
            description = "draw a chart: a flowchart of steps, a process or how something works, or ideas " +
                "grouped by kind (a SWOT, pros and cons)",
            instructions = "Find the steps or the ideas first, in the notes or in what the request says. For " +
                "steps, write each arrow from one step to the next; a decision is a step ending with ?, with one " +
                "arrow for each answer. For ideas by kind, write a heading for each kind (## Strengths) and its " +
                "ideas under it, with no arrow. Propose it with make_chart.",
            work = WorkKind.WRITE,
            // Offered to any writing, the E4B drew charts nobody asked for after a step made twice (dogfood 2026-12).
            tools = setOf(ChangeTools.makeChart.name),
            // A chart's turn makes no new note: "mejora el gráfico" also wrote one of the ideas added (the user suite,
            // 2026-12-08). Its appends only put the chart in a note: "agrégale al gráfico un paso" appended the step to
            // the recipe as well.
            instead = setOf(
                ChangeTools.writeNote.name,
                ChangeTools.notesFromText.name,
                ChangeTools.createNote.name,
                ChangeTools.changeLine.name,
                ChangeTools.rewriteNote.name
            ),
            appends = Regex(pattern = "!\\[\\[[^\\]]+]]")
        ),
        Skill(
            name = "meeting notes",
            description = "turn rough notes of a meeting into tidy ones",
            instructions = "Read the rough notes. Write: the date and who was there, if written; Decisions, " +
                "one a line; Tasks, as open tasks with who does each and its date when one is said (ask " +
                "date for a day named as a phrase); Open questions. Keep every name and figure as written " +
                "and leave out a section that would be empty."
        )
    )
}
