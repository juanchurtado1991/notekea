# Dogfooding the chat, December 2026

The developer's goal for this round (2026-12-07): the chat reliable for a normal user. Each failure found by using
it as a person would (the developer's own use of the app, and `ChatProbeChatModelTest` sessions on the Mac with the
E4B over a copy of the Sample Vault) is logged here with its cause and the fix, dated. The files the chat wrote are
read, not its summary.

How a session runs: `docs/HANDOFF.md`, "Dogfooding the chat".

## 2026-12-07

### Mac session 1 (E4B, Sample Vault, main of 14:30)

| # | Request | What happened | Cause | Status |
|---|---|---|---|---|
| 1 | "crea una nota con la receta de arepas de queso" | The note copied `Recipes/Arepas` with no cheese, `[[Arepas]]` after every line, a stray image callout | A recipe asked for is general knowledge, routed as a note written from the vault's notes alone | Open (writing) |
| 2 | "hazme tarjetas de estudio de mi nota Deep Work" | One card, an awkward question; make_cards called twice | Cards' questions; the repeat below | Open (cards) |
| 3 | A flowchart of making arepas | Only the "yes" branch of "Doradas?", then cards nobody asked for | make_cards offered to every writing turn; after make_chart was made again the reply asks for "the next change" | Fixed: cards and charts only for their skill |
| 4 | Pomodoro research on the web | "¿web o notas?" with tool calls as options | The probe has no network; after a failed search the repeat reply asks for another tool | Open (failures) |
| 5 | Books list "with its author" | No authors, though each book note has `author:` | write_note does not give the writer the notes' properties | Open (writing) |
| 6 | Habit stacking in Atomic Habits | not found | Right: the note does not say it | — |
| 7 | Reading list pending | Deep Work, Dune, Sapiens | Right | — |

### The developer's use of the app (model medium, Ghost Serializer notes)

| Request | What happened | Cause | Status |
|---|---|---|---|
| "crea tarjetas de estudio sobre ghost" | Good cards, then a chart nobody asked for | make_chart offered to every writing turn (as #3) | Fixed: cards and charts only for their skill |
| "puedes crearme un gráfico de cómo funciona bubble sort" | The chart, then cards nobody asked for | The same, the other way | Fixed |
| "clip" of a GitHub repository and a github.io page | `NOT_ARTICLE` failed the whole proposal | The clip takes articles only; one failed step drops the rest | Open (failures) |
| "créala" | An empty note | create_note chosen for a note the conversation said what to hold | Open (writing) |
| "crea notas con lo que encontraste" | Notes titled "Creación de Notas" | notes_from_text read the wrong text | Open (writing) |
| "crea notas sobre ghost busca en internet" | The URL appended to `Notekea/Memory` | The chat's own note is writable as a person's | Open (writing) |
| "viste en github?" | "Eu vi no GitHub." | The answer's language is not held to the person's | Open (language) |
| "la nota no dice nada útil" | Talks about `Notekea/Memory` | "la nota" across turns is not the note of the last turn | Open (referent) |
| "que es ghost serializer" | Searched the web and waited for approval, though a note answers it; sources unmarked | The web asked before the notes | Open (web) |
| Cards in the Ghost note | All in one paragraph; each question starts with the note's name | One card a line with no blank line; the note's name in the prompt's question | Open (cards) |
| Bubble sort's chart | "If yes"/"If no" as boxes, "Stop" as a label; "Miré las tareas" seven times | A chain written instead of one arrow per answer; repeated steps' names | Open (charts) |
