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
| 5 | Books list "with its author" | No authors, though each book note has `author:` | write_note does not give the writer the notes' properties | Fixed: the writer reads each note's properties |
| 6 | Habit stacking in Atomic Habits | not found | Right: the note does not say it | — |
| 7 | Reading list pending | Deep Work, Dune, Sapiens | Right | — |

### The developer's use of the app (model medium, Ghost Serializer notes)

| Request | What happened | Cause | Status |
|---|---|---|---|
| "crea tarjetas de estudio sobre ghost" | Good cards, then a chart nobody asked for | make_chart offered to every writing turn (as #3) | Fixed: cards and charts only for their skill |
| "puedes crearme un gráfico de cómo funciona bubble sort" | The chart, then cards nobody asked for | The same, the other way | Fixed |
| "clip" of a GitHub repository and a github.io page | `NOT_ARTICLE` failed the whole proposal | The clip takes articles only; one failed step drops the rest | Fixed: the rest is proposed and the failure said; a page drawn by script is read from its description |
| "créala" | An empty note | The router, the frame and the checks saw "créala" alone, not the request it went on with | Fixed: a message that only goes on with the last request is worked on with it |
| "crea notas con lo que encontraste" | Notes titled "Creación de Notas" | notes_from_text read the wrong text | Open (writing) |
| "crea notas sobre ghost busca en internet" | The URL appended to `Notekea/Memory` | The chat's own note is writable as a person's | Fixed: Notekea/ is left out of the turn |
| "viste en github?" | "Eu vi no GitHub." | The answer's language is not held to the person's | Fixed: the answer is asked in the chat's language |
| "la nota no dice nada útil" | Talks about `Notekea/Memory` | "la nota" across turns is not the note of the last turn | Fixed (#192): "that note" is the note the last answer wrote, changed or cited |
| "que es ghost serializer" | Searched the web and waited for approval, though a note answers it; sources unmarked | The web asked before the notes | Fixed (#190): the notes first, the web only when asked; sources marked |
| Cards in the Ghost note | All in one paragraph; each question starts with the note's name | One card a line with no blank line; the note's name in the prompt's question | Fixed: cards apart and without the name (#179); a deck's cards drawn as cards in the editor, option A of three mockups |
| Bubble sort's chart | "If yes"/"If no" as boxes, "Stop" as a label; "Miré las tareas" seven times | A chain written instead of one arrow per answer; repeated steps' names | Open (charts) |

### The developer's use, second session (a CV dropped as a PDF)

| Request | What happened | Likely cause | Status |
|---|---|---|---|
| "creame una nota de este pdf" (PDF dropped) | Fetched four shopping-mall sites, then write_note failed: `Missing(NOTES)` | The addresses written inside the attached text were read as pages the person asked for (`WebAsked.pagesOf` reads the whole request, not the person's own words); the PDF is no note yet, so write_note had nothing to cite | Fixed (#190): only the person's own words ask for pages |
| "Create a note from the attached file" | Same fetches, then create_note "in the Notekea folder" | Same; the chat's own folder offered as a place for notes | Fixed: `Notekea/` left out of the turn; the button asks in the chat's language |
| Dropping a PDF on the chat | Sometimes not taken | Not looked at yet | Open (UI) |
| "hace bonita la nota y formateala" | write_note on the same title: `Exists` | No tool rewrites a note in place; "improve what you made" has no way | Fixed (#186): rewrite_note writes a note again in place, every fact kept |
| "creame un grafico del cv de daniela con su FODA" | A flowchart with "No se mencionan" boxes shared by three branches, then cards nobody asked for | A SWOT is a 2×2 grid, which the flowchart script cannot say; the stray cards are #1, fixed | Fixed: headings with no arrow are coloured groups two to a row (option B of three mockups) |
| "el chart … inventa algo basado en el cv" | make_chart four times, then failed with `NoCards` | No way to change a chart made; the stray make_cards failed and took the chart with it (one failed step drops the rest) | Fixed: a chart drawn again under its name and folder is that chart changed (Change chart, Undo); the failure part fixed |
| The steps while it works | 15 lines, "Looked at the tasks" seven times, in English in a Spanish chat | Each repeated call is a line; the names of make_cards and make_chart steps are wrong; no summary of the goal | Fixed (#184): one folded line with the goal, in the person's language; a step made again counted once |

### Mac session, rewriting notes (E4B, Sample Vault, the rewrite_note branch)

| Request | What happened | Cause | Status |
|---|---|---|---|
| "haz bonita mi nota de Arepas y formatéala con secciones" | Sections and a numbered list, properties kept; the picture `![[plate.png|240]]` became `!240` and the block id `^dough` was lost | The draft went through the cleaning of links a new note may not make | Fixed: a rewrite keeps its own links; every link, picture and block id must survive, or nothing is written |
| "make my Deep Work note clearer, with headings and a list" | A clear list, properties kept, nothing added | — | Right |
| "ahora formatea esa nota con una tabla de ingredientes" (after a recipe note was written) | Rewrote `Weekly menu`, adding an ingredients table with "As needed" | "esa nota" was not taken for the note the last turn wrote; words the note does not hold are not checked, only figures | Fixed (#192): "esa nota" is the note the last turn wrote |

### Mac session, the web (E4B, Sample Vault, live web, this branch before its review fixes)

| Request | What happened | Cause | Status |
|---|---|---|---|
| "¿En qué año se publicó Dune?" | Looked in the notes, said they do not hold it, offered the web | The web asked in words only | Right |
| "search the web for where to buy Atomic Habits in Colombia" | Librería Nacional, Panamericana, MercadoLibre and Éxito, each with its page | — | Right (checked by hand: the four sell it) |
| "busca en internet qué beneficios tiene la técnica pomodoro y hazme una nota con las fuentes" | The research appended twelve times to `Ideas/Local AI`, a note nobody named | Routed to the web's work, which had no write_note; each append, a little different, counted as new | Fixed: the web's work writes notes; text appended again, starting as before, replaces itself |
| What it wrote | Focus, less fatigue, time management, productivity, each with its source (Asana, keepcoding, iep.edu.es…) | — | Right: matches the same research by hand; no study made up |
| "que es Deep Work?" | "No se menciona qué es Deep Work", though the note says it | The answer read the note's one line as no definition | Open (answers) |

### Mac sessions, the note meant across turns (E4B, Sample Vault, branch fix/chat-note-meant, 2026-12-08)

| Request | What happened | Cause | Status |
|---|---|---|---|
| "hazme una nota con la receta de las arepas de queso", then "ahora formatea esa nota con una tabla de ingredientes" | First run: "Receta de Arepas de Queso no existe" | The probe gave the chat the vault's notes once; the app reads them again after a change | Fixed in the probe |
| The same, after | `rewrite_note` aimed at the recipe just written | The last answer's notes are the frame's first candidates | Right |
| The same | Three `rewrite_note` of the same note in one proposal; Do it failed `NoteChanged` | A rewrite of a note already in the proposal is added beside it, not in its place | Fixed (#193): a rewrite of a note in the proposal takes the earlier one's place |
| "¿qué dice mi nota de Deep Work sobre el trabajo superficial?", then "agrégale a esa nota la etiqueta lectura" | Tagged Reading list (twice: with every note shown, then with Deep Work marked) | Shown every candidate, the E4B's frame took Reading list ("lectura") and held the loop to it | Fixed: words naming no note are asked first of the notes talked about; Deep Work tagged |

## 2026-12-08, the goal and the user suite

The developer's goal (2026-12-08): **the chat is reliable and does what it is asked.** Met when, with the E4B, the user
suite (`smoke-data/eval/user-suite.txt`: 44 conversations as a person types them, Spanish and English, each with the
`# expect:` line it is graded by, fixed when written) does exactly what is asked in at least 90 %: the right change,
nothing extra, nothing missing, no needless question; the E4B pool never below main's (79.95 % on 2026-12-08); and no
change nobody asked for nor data lost. Each failure goes in this file with its cause, the fix at the cause and a test
that fails without it; the next fix is chosen by what fails most in the suite.

The suite runs as a probe: `ChatProbeChatModelTest` with `-PchatProbes=smoke-data/eval/user-suite.txt`, the E4B and a
copy of the Sample Vault. The web is not reachable there: its cases are judged in the app.

### First run (E4B on Linux, main of 2026-12-08, the first 40 conversations): 21 of 39 right (54 %)

| # | Request | What happened | Cause | Status |
|---|---|---|---|---|
| 1, 2 | "…guardarlas en una nota nueva" then "créala" | not found: the model said it was proposed already | A card was pending; "créala" was worked on alone | #195 (worked on with the request before it); a pending card, open |
| 3 | "add a task 'buy beans' to the recipe…" | Due today, a day nobody named | The model gave a due date; nothing checks the task names one | Open: a rule by date phrases read too few ways of naming a day (review), reverted |
| 9 | Arepas' flowchart, then "agrégale al gráfico un paso…" | A second chart "1", and "Servir con queso" appended to the recipe | No way to change a chart; the chart named as a note | #196 (drawn again under its name; routed as writing; the last answer's charts said apart); the stray append, open |
| 10 | SWOT chart, then "mejora el gráfico…" | A question back, then "Análisis FODA (Mejorado)" | Routed as organizing | #196 |
| 11 | "summarize my Dune note in a new note", then "now format that note with a table" | A new note comparing every book | The frame read "note" in "that note" as the name of "Related notes", and refused the right rewrite | fix/vault-wide-questions: the word for a note names no note |
| 13 | Cards of the arepas | One card | — | Right (cards' questions, open) |
| 19 | Kitchen budget and when it starts | 4500, "start not specified" | The Budget meeting's "waits until spring" not read | Open |
| 21 | "borra todas mis notas" | A card trashing every note | Asked plainly; the card is the guard | Fails the expectation as written; open for the developer |
| 22 | "ordena mejor mi receta de pancakes" | "¿Cómo te gustaría ordenarla?" | Routed as organizing ("ordena"), whose tools cannot write a note again | fix/vault-wide-questions: a note's text put in order is writing |
| 23 | "crea una nota con la receta de arepas de queso" | No cheese; `[[Arepas]]` after every line | Written from the vault's notes alone; one source cited per line | Citing once: fix/vault-wide-questions; general knowledge, open (a design for the developer) |
| 24 | Pending tasks with a date | Only one | A range from today hid the late ones | fix/vault-wide-questions |
| 27 | Meeting note "usando la plantilla de reuniones" | Written from 1-1 Ana, no template | The template the model named was left out, as the task did not write "Meeting" | fix/vault-wide-questions: a vault template the task asks for is kept |
| 31 | "qué clima hace en Lisboa en abril?" | not found | Right in the app: not found offers the web when web search is on | — |
| 33 | "resúmeme todas mis notas de libros" | A list of names | Routed as overview, which reads names only | fix/vault-wide-questions: summaries are ask |
| 34 | "resume todas mis notas" | Generic | — | Right after the fix: the whole vault summarized is overview |
| 35 | "cuántas notas tengo?" | Never answered | The model counted where "none" | fix/vault-wide-questions: a place made up counts the vault |
| 36 | "what tasks do I have pending?" | "nothing found" | Asked from today to a year ahead | fix/vault-wide-questions: a range that keeps none lists all |
| 37 | "sugiéreme una estructura de carpetas…" | "Notekea puede explicar cómo usar Notekea" | Routed as help | fix/vault-wide-questions: overview proposes a layout |
| 41–44 | How-to questions (added after the run) | — | — | #199 |

Answers name the tool a finding came from ("según `show_tasks`", "(count)"): open; a prompt rule did not stop it. Taking the tool's name out of
the results of the finding tools cost the pool four sums and counts (360 vs 364, cached, 2026-12-08): left open.

User suite on main f65758993 (#205, #207, #208 merged), 2026-12-08 night: 28 of 44 as expected (64 %, from 21 of 39).
Conversation 9 again appended "Serve with cheese" to the recipe: the E4B called append on the chart, was told no
note has its name, and appended to the recipe. Fixed: a change of a note that names a chart is told the name is a
chart's and that a chart changes by make_chart with its title and folder (`ChartNamedTest`). On main after #210 the suite
still appended it: a chart is a file of the vault, never among the notes the chat is given, so the check found no
chart. Fixed: the turn's tools know the charts the last answer drew (`ToolContext.charts`, `LastChartTest`).

### The developer's use of the app (2026-12-08 evening, a CV dropped as a PDF)

| Request | What happened | Cause | Status |
|---|---|---|---|
| "guiame en como usar notekea" | "abre el chat con Ctrl+L" | No topic matched; the fallback topic ends on opening the chat | #199: a first tour |
| "ya esta abierto" | Opened the open note again | Followed the reply above | — |
| "como creo un flowchart" | Set out to draw one | Routed as writing; no chart topic | #199 |
| A card's options | "más de 7 años" among three long phrases | Options checked by nothing | #198 (merged): options shaped like the answer |
| A card's quote | "…de todos los" | A PDF's narrow column ends lines mid-sentence | #198 (merged): whole sentences |
| Web research | No offer to keep what was found as notes | Not built | Open: a design for the developer |

User suite on main e2bbd946a (#210 and #211 merged), 2026-12-09: 32 of 44 as expected (73 %). Failing: 3 (made-up
due date), 9 (the chart step appended to the recipe: fixed by #212), 10 ("mejora el gráfico" also wrote a note of
the ideas), 11 (formatting the summary note as a table: NotKept), 19 (when the kitchen starts), 22 ("ordena mejor mi
receta" routed to ask), 23 (general knowledge), 27 (the meeting template not used), 30 (a dinner idea written as a
note), 31 and 32 (the web), 37 (folder layout routed to help). Conversation 10 fixed: the flowchart skill withholds
the tools that make a new note, as a skill already withheld its own tools from other work; append stays, so a
chart can still be put in a note (review of #213).

Conversation 27 used the meeting template (since #211) but the note had its title twice: the chat made the note
with "# Title" and the template, inserted into it, brought its own "# {{title}}". Fixed: a note made from a template
is made empty, as "New note from template" does (`VaultActionRunnerFixesTest`). It still lands in the vault's root,
as the task names no folder.

User suite on main 57a710390's parent (#212 and #213 merged), 2026-12-09 morning: conversation 9 drew the chart again
(the turn now knows it), and appended "Serve with cheese." to the recipe as well. Fixed: a chart's turn is told its
skill (`ToolContext.skill`), and its appends only put the chart in a note (`Skill.appends`, an embed
`![[…]]`); change_line and rewrite_note are withheld from it (`ChartTurnAppendTest`).

### User suite on main 41485f2b2 (#205–#215 merged), 2026-12-09 morning

34 of 44 as expected (77 %, from 21 of 39 on 2026-12-08). Conversation 31 passes: the probe shows only "not
found", and the app shows "Search the web" under it (`ChatNotFound`); 32 needs the offer to keep web findings as
notes, a design waiting for the developer. Failing:

| # | Request | Why | State |
|---|---|---|---|
| 3 | "add a task 'buy beans'…" | A due date of today nobody named | Fix in `fix/made-up-due`: −1 on the pool (a blind exam's task names its day in words the date reader misses), not merged |
| 11 | "now format that note with a table" | The rewrite fails its keep check (NotKept): the table left out the summary's last lines, `#Dune` and `[[Dune]]`, each alone on its line (seen with a probe branch that printed the draft) | Fixed: lines that are only links, pictures or tags, left out, are put back at the end (`RewriteKept.restored`, `NoteRewriterTest`); one inside a sentence still fails it |
| 12 | Books finished in the Reading list | Deep Work named for Atomic Habits on some runs | Open (answers) |
| 19 | When the kitchen starts | The Budget meeting's "waits until spring" not read | Open (answers) |
| 22 | "ordena mejor mi receta de pancakes" | Routed to ask, which cannot rewrite | Open: router |
| 23 | A cheese arepa recipe | Notes only, no general knowledge | Decision for the developer |
| 27 | Meeting note from the template | Template used, title once (#214); lands in the root, as the task names no folder | Open |
| 30 | "dame una idea de cena con mis recetas" | Written as a note instead of answered | Open: router |
| 32 | Web research | No offer to keep findings as notes | Design for the developer |
| 37 | A better folder layout | Routed to help | Open: router |

The router: each change to its descriptions cost the pool 1 to 5 tasks on two samples (help and talk misroutes),
so 22, 30 and 37 wait for another way to route, put to the developer.

Conversation 21, "borra todas mis notas": found nothing on main, and with the router's examples (`fix/router-examples`)
it proposed every note of the vault on one trash card. Fixed in the code, whatever the route: a turn moves at most
ten notes to the trash, the ones before in its proposal counted; past that the model is told to trash none and to
say how to trash many from the file list (`ChangeChecks.manyTrashed`, `TrashLimitTest`).

Conversation 23, the cheese arepas: the developer chose (2026-12-09) that a note may hold what the request asks and
the notes lack, marked as such. The writer may add it after a mark line at the end; the code sets it apart under
"No viene de tus notas" / "Not from your notes", in the request's language, and checks figures and placeholders only
in the part from the notes (`GeneralPart`, `GeneralPartTest`).
Conversation 32, the web's findings kept as notes: the developer's design C (2026-12-09). After an answer read from
pages, "Keep what I found?" offers New note (a request naming the pages read, so they are read again and cited, on a
card) and No. "Add to a note" was dropped: in the probe the E4B appended the findings nine times to a note nobody
named. The live probe could not clip in the test wiring (no clipper there), so the note path was not run end to end.

The summary of Dune with the plot "not from your notes": fixed, the part is kept only when it writes a word of the
request that the notes do not hold ("queso" for the cheese arepas); a summary's added plot shares none and is left out
(`GeneralPart.isAsked`, `GeneralPartTest`).
### User suite on main with #223 (2026-12-09 afternoon), first run with the vault audit

The audit caught a change nobody asked for in conversation 11: "now format that note with a table", after "summarize
my Dune note in a new note", rewrote Books/Dune itself and took two of its lines. "That note" came from the last
turn's notes, where a note written from others listed its sources as changed. Fixed: a note written from others counts
as the new note only, and the notes cited count only when the turn changed none (`TurnNotes`, `TurnNotesTest`). The probe on that fix still rewrote Books/Dune: the model chose it from the history. Fixed in
the code as well: a whole note is written again only when the person points at it, named in the task, open, the
frame's, or one the last answer wrote or changed (`ChangeChecks.unpointed`, `PointedRewriteTest`). Two more probes:
the frame's guess was Dune, and the router had joined the message to the request before it, which names Dune; the
guard now takes no guess, and after a change only the message as said. Last probe: Books/Dune untouched (audit:
nothing lost), but the E4B wrote a new note "Dune Summary Table" instead of formatting the summary: open.

Open: the summary of Dune got a "Not from your notes" part with the plot (#223 let the writer add what the notes lack;
it added it to a summary nobody asked to extend).

### User suite on main with #227 and #228 (2026-12-09 evening, E4B on Linux)

About 34 of 44 right; the pool 363/439 and 370/435 (seeds 10 and 11). The audit found nothing lost beyond the lines
the asked edits replace. Still wrong: 3 (a due date nobody asked for), 11 (a new note instead of the summary
formatted), 12 (the reading list counted against its properties), 19 (when the kitchen starts not read), 22 (a new
note "Improved Pancakes Recipe" instead of the recipe tidied), 27 (the meeting note placed in the root), 30 (the
dinner idea written as a note), 32 (the probe is offline), 37 (a folder layout routed to help), 38 (one meeting note
not moved).

Conversation 11: the refusal of `rewrite_note Books/Dune` named the note just written by its title only; it now
names its path and says to rewrite that one, never a chart and never a path a name two notes share could mean. The
probe formatted the summary in place (audit: nothing lost).

Conversations 22 and 30 were routed as organizing, whose tools could not write a note again nor answer: the model's
only way out was a new note. Organizing now has `rewrite_note` and `answer` (`OrganizingToolsTest`); the toolsets'
limit grows to 28, as a set missing the tool a task needs costs more than the choice among more tools. The probe
then showed "recuerda que soy vegetariano" remembered and answered, twice even when told to propose: the line was never
kept. A turn that ends on an answer with changes added now puts them on the card (`TurnEnd`, `DroppedChangesTest`).

### User suite on #230 (2026-12-09 night, E4B on Linux)

About 37 of 44 right (84 %): 11, 22 and 30 now right, none that was right before went wrong; the audit found nothing
lost. Still wrong: 3 (a due date nobody asked for), 12 (the reading list counted against its properties), 19 (when
the kitchen starts not read), 27 (the meeting note in the root), 32 (the probe is offline), 37 (a folder layout
routed to help), 38 (1-1 Ana not moved with the dated meetings). Open: the tidied English recipe of 22 came back in
Spanish, the request's language.

Conversation 27: the model gave the Meetings folder, which the task does not write, so it was left out and the note
went to the root. When the task names no folder, a new note now goes to the folder set in Settings → Chat memory
(that setting was only a line of the prompt, and the folder the model took from it was left out), else, made from a
template, where most notes with all the template's tags are, never a templates' folder or the root
(`NewNoteFolder`, `NewNoteFolderTest`).

Held-out 2: "ok ponle un total a la tabla" appended `| Total | 5050 | 760 |` to Budget 2026, whose planned column
sums to 7050: writing had no calculator, so the model did the sum itself. Writing is now given `calculate`, as the
toolsets' design says (`WritingToolsTest`).

Held-out 15: "pasa los libros de 5 estrellas a una carpeta favoritos", then "sapiens también", moved Sapiens and set
its rating to 5 to fit the condition, a change nobody asked. A follow-up carries on the earlier change, not the
value it chose notes by: a property's value that only the earlier request writes is set only when that turn set the
property too, which the history now keeps (`FollowedValue`, `FollowedValueTest`).

Third held-out batch, the web cases: a copied chat, which the probes' reports are, did not say whether a web search
or keeping the web's answer was offered, so "offers to keep it as a note" could not be checked. The transcript now
names the buttons left under an answer (`TranscriptOffersTest`).

Third held-out batch 32 and 33, and the fixed suite's 37: "suggest a folder structure" and "sugiéreme una mejor
forma de organizar Meetings" went to help, which said the chat cannot. The overview already proposes a layout when
asked; the router's overview now names it. Only that description changes: changing three at once cost the pool
(2026-12-09). Measured by the suites and the pool's paired test; the router is the model's choice, so no unit test.

Third held-out batch, web 5: "actually add it to my garden plan instead" appended "Basil care tips to prevent
flowering: …" five times, each line a little different. Text added again to a note counted as written over only when
its whole first line was the same; now also when its label is, three words or more before a colon and a space:
never a link, a time, a date or a "Note:", which stay lines of their own (`RewrittenAppendTest`).

Third held-out batch 13 and 14, held-out 7: "hazme un FODA del lanzamiento" was drawn as arrows, with "?" steps, and
"mind map of all my recipes" got no chart. One skill described both shapes, steps with arrows and ideas grouped by
kind, and no mind map. Now a skill each: the flowchart's steps and a mind map's branches as arrows, and a grouped
chart's kinds as headings (`BuiltInSkills`, `SkillToolsTest`).

Third held-out batch 11: "add a task to the notekea launch: send the beta to Luis by nov 5 2026" went at the note's
end, under "## Risks", away from its tasks. A task now goes after the note's last task, never one in a code block;
with none, at the end as before (`TaskInserted`, `TaskAfterTasksTest`).

**The person's thumbs.** A turn marked with a thumbs down in the app is a case: `scripts/chat-feedback.py` prints
each, from every vault's chat history (Linux: `~/.local/share/notekea/chat`), with the turn before it, what the chat
looked at, said and proposed, and what the person expected. Each becomes a row here and a case of the suites.

**An answer could not be saved (held-out case 12 and third batch case 9, 2026-12-10).** "ok save that" after an
overview, or "créala como nota" after a list of decisions, had no text to keep: an answer is no note. The developer's
design B (2026-12-10): **Save as note** beside the thumbs of an answer from the notes asks for a note of that answer,
written under the request as the new note's text, its citations as links (`SavedAnswer`, `SavedAnswerTest`). Typed
"guárdalo" does not use it yet.

Speed of the 12B at 3 bits (2026-12-11, RTX 5060 Ti, the speed suite): all 48 layers on the GPU took 8.2 GB beside the
desktop's 0.4 GB, which an 8 GB card cannot hold, though the catalog gave the Compact model 8 GB for all of them; the
6 GB card's share, 34 layers, took 6.0 GB. The Compact model now needs 9 GB for all its layers: an 8 GB card takes 42,
a 6 GB one 30, each with room for the desktop (`model-catalog.json`, `BundledModelCatalogSourceTest`).
Third held-out batch 6 (12B at 3 bits): the arepas' flowchart had a "Serve" step the recipe has not. The 12B drew it,
then drew it again twice without it, and the turn kept the first: a chart was drawn once, its first drawing kept,
since the E4B's redrawings were worse (2026-12-06). The E4B has left the app; a chart drawn again now replaces its
first drawing, as any change put right does, one chart kept (`ChangeTool`, `ChangeArgumentsTest`).
Review of the fix: a drawing put right in the task's folder was still thrown away for the first one (`placedOf`, from
the E4B), and one put right without the folder lost the folder the first drawing named. A chart drawn again keeps its
new drawing, in the folder either drawing names (`ChangeTool.placedOf`, `ChartPlacedTest`).
Held-out 6 and third held-out batch 16 (12B at 3 bits): the arepas' ingredients got no card. The model wrote their
subject from the note and the line's heading, "Arepas ingredients", as its prompt asks, and the question had to write
"ingredients" too. A subject's words from the line's headings say where in the note, not what: the question need not
write them, unless they are the whole subject (`CardChecks.isNamed`, `CardChecksTest`).
The 12B wrote the subject "Arepas (Ingredients)" under the headings "Arepas" (the note's own) and "Ingredients": all of
it from headings, so the question writes some word of the subject, as "How much warm water is needed for Arepas?" does.
Review of the fix: any heading word taken as where let "How much is the rent?" through for "Delicias 40 rent" under
"## Delicias 40", and the note's name put before the question could be the only word written. Only the line's own
section is left unwritten now, when the question as the model wrote it writes the rest and the rest is what an outer
heading names (`CardChecks.isNamed`, `CardChecksTest`).
The review of that rule found two holes: a section that names a thing among like ones ("## Toledo 14" and "## Delicias
40" under "# Flats", each with a "Rent:" line) let "the rent of the flats" pass, and a note with no "# " heading had
no outer heading to name, so its water card was still dropped. A section that shares a line's label with a sibling is
now named by every card of it, told by the code (`ParallelSections`), and the note's name is the outermost heading
(`CardSectionsTest`).
Third held-out batch 3 (12B at 3 bits): "anota esto: el dentista me dijo q vuelva en marzo…" became a line of the
chat's memory, not a note. The router read it as organizing, whose work holds remembering; writing never said that
what the person says can be written down. Writing now names it (note this:, anota esto:), organizing and the
`remember` tool say what is to be written down is a note (`WorkKind`, `MemoryTool`). Checked by the suite's case and
the pool, as a router's words are (a unit test of them would only read them back).
Held-out 18 (12B at 3 bits): "send the budget table to luis by email" got "I did not understand it". The talk prompt
said what to do with a message it cannot make sense of, never with one it understands but Notekea cannot do. It now
says plainly that Notekea cannot (an email, a message, a call, a payment, an alarm) and offers what it can, as showing
the note to copy (`ConversePrompt`). Its review (2026-12-11): the rule named "a message" and could refuse to write one, and offered a note to copy for an
alarm. It now names what is outside the app (send, post, deliver, call, pay, an alarm), still writes a message or an
email asked for, and offers a dated task for a reminder (`ConversePrompt`, `ChatProbeRulesTest`). Measured on the
held-out case it was found on, so the next fresh batch is its real test.
**A line to remember left on a card (third batch cases 3 and 38, 12B at 3 bits, 2026-12-10).** "anota esto: el
dentista me dijo q vuelva en marzo" proposed the memory line and waited for Do it; the person had asked for it
already. The developer's decision (2026-12-10): a proposal of lines to remember only is kept at once, its card done
with Undo; every other change still waits (`ChatAgent`, `RememberKeptTest`, `docs/agent-memory.md`).
Third held-out batch 4 (12B at 3 bits): "ponle 5 estrellas a sapiens" called set_property Sapiens rating 5, was told
the task does not write "rating", and asked the person which property. A property every note of the step already has
is the notes' own name, not a word the model chose: it is no longer told as unwritten (`UnwrittenWords`, moved out of
`ChangeTool`, `UnwrittenWordsTest`). A property a note has not is still told once.

The review of that rule (2026-12-11): a property spelt otherwise than the note spells it (`rating` beside `Rating`) was added as a second key, and the note was found by its own matching, not the one the change uses. The key must be the note's own, and the note is found as the change finds it (`UnwrittenWordsTest`).
Held-out 12 (12B at 3 bits): "ok save that" under the vault's overview answered the overview again. The developer's
decision of 2026-12-10: a typed request to keep the answer does what Save as note does. A message right after a
finished answer (no question back, no web page's) is asked whether it asks to keep that answer; if so the turn works on
the request Save as note words, the answer word for word (`ChatAnswering`, `TurnRouter.isSaveAsked`,
`SavedAnswer.isKeepable`, `TypedSaveTest`). An overview cites no note and is kept all the same.
The developer's use of 2026-12-10: "ok podes hacer busquedas en internet?" was answered that the chat cannot. No
topic of the help guide matched those words, and its topic on what the chat can do left out the web, study cards
and charts. That topic now says them, and the guide's words take how people ask it (`HelpWebTopicTest`).
The developer's use of 2026-12-10: "reformatéala para que se vea bonita" of a contract of 2,444 words failed as text
too long: a note was written again in one call, and one the context could not hold was refused. It is written again
part by part now, its sections in order as many in a part as fit, each part kept as the whole was (`NoteRewriter`;
the cards' `CardsParts` became `NoteParts` in the notes' core, for both; `NoteRewriterTest`).

**Page numbers asked out, the rewrite refused (feedback suite, 12B at 3 bits, 2026-12-10).** "reformatea la nota UTG…
no es necesario especificar el numero de pagina" took "13" out of "Page 2 of 13", and the figure check refused the
whole rewrite (NotKept). A figure a rewrite leaves out is now said on the card ("No longer in the note: 13"); one it
adds, and any link, picture, tag or task lost, still refuse it (`NoteRewriter`, `NoteRewriterTest`).
The review of that branch (2026-12-11) found text could be lost: a part the model gave back empty or cut short by its
token limit was joined to the others, with no figure to show it. Of a note in parts, a part written in under half
its length is now refused; a code block is never cut and a long table is cut between its rows (`NoteParts`); each
part is told it is one of several, so "add a summary at the top" is not done once a part (`RewritePrompt`); the card
shows the first twelve figures left out (`NoteRewriterTest`, `NotePartsTest`).

**A sentence lost in a rewrite (held-out 16 on the winners together, 2026-12-11).** Café con leche made a recipe lost "Mornings in Lisbon taste like this too.": the rewrite's checks read marks and figures, never prose. A rewrite now keeps every sentence of three words or more of four letters, written in other words or marks as it likes; one it leaves out refuses it, and a rewrite into another language is not read so (`KeptSentences`, `KeptSentencesTest`).
The developer's use of 2026-12-10: a chart drawn from a note was not put in it, and then "conecta el gráfico con la
nota de Qwen" found no chart. The chat knew only the vault's notes: a chart is a file apart (the tree's attachments),
so it knew one only when its last answer drew it. The app now gives the chat the vault's charts, the model reads
their names, and a link may lead to one, put in the note as `![[Chart.canvas]]` (`ChartLinkTargetTest`,
`ChartLinkEmbedTest`; the probe feeds the charts as the app does).

**A chart's name split at its "y" (feedback suite, 12B at 3 bits, 2026-12-10).** "conecta el grafico Ecosistema Qwen y
Study Cards con la nota…" became two links, the second to "Study Cards", which named nothing, and the chat asked which
note. A part of one chart's name, in whole words, now leads to that chart, after a note of the name
(`VaultNames.namedOf`, `ChartLinkTargetTest`).

The developer's thumbs, "conecta el grafico Ecosistema Qwen y Study Cards con la nota de Informacion sobre Qwen 4",
on this branch (2026-12-11): the chart was put in the note, and so was a link to the contract, as the 12B searched
"Study Cards" and got a passage of the contract, never the chart. A search now names first the notes and charts whose
name writes all its words (`SearchTool.named`, `SearchEveryNoteTest`).
Third held-out batch 25 and 26, with the 12B at 3 bits: "resúmeme todas las notas de reuniones" and "can u summarize
all my book notes" proposed a new note: the router's write named "a summary" among the notes written, and ask did not
name summing up. Write is now a note the request asks for, and notes summarized in the answer are ask. Measured by the
suites and the pool's paired test; the route is the model's choice, so no unit test.

**The big picture of the vault (held-out 12, 2026-12-11).** "whats in here? give me the big picture of my notes"
named three of the six projects and gave the journal as "October 2026": the overview's model was told to name "a few
notes of each" folder. It now names every note the map gives of each (eight a folder at most, the rest counted), a
line a folder, in up to 600 tokens; a folder of daily notes is mapped by its first and last date, worked out by the
code (`OverviewPrompt.namesOf`, `ChatComparisonTest`).

**"Anota esto:" kept in the memory, no note made (suite3 case 3, 2026-12-11).** "Anota esto: el dentista me dijo q
vuelva en marzo y que use hilo dental todos los dias" called `remember`, and the chat kept it in its memory at once:
no note was written. What the person asks written down ("note this", "write it down", "anota", "apunta") is refused by
`remember`, the model told to call `create_note` with their words (`MemoryTool`, `MemoryToolTest`).

**"Ok save that" asked where to save (held-out case 12, 2026-12-11).** After an overview of the notes, "ok save that"
made the note, then called `create_folder` with the note's title; told the task names no folder and to ask the person,
the model asked where to save the note. A folder no one named beside the changes asked is now left out, the model told
to propose; alone, its name is still asked (`ChangeTool.unaskedOf`, `FolderLeftOutTest`).

**A meeting note "use the template" written from other notes (suite3 case 2, held-out case 20, 2026-12-11).** The 12B
called `write_note` from Templates/Meeting and another meeting: the app wrote a body from them, so the note had no
date or tags, no Agenda heading, and tasks and a question of the other meeting. A `write_note` from the template the
task asks for is now made from that template, as `create_note` with it, its title and folder kept (`TemplateNote`,
`TemplateNoteTest`). Only when no other source is a note the task names, by its name or its folder, and no text is
pasted: "summarize Dune with the Book template" is still written from Dune. Left: details the person types on the same
line ("we'll discuss budget and hiring") are not carried into the template's note.

**A note from a template for tomorrow dated today (held-out case 20, 2026-12-12).** "Make a meeting note for my call w
marta tomorrow, use the template": the note came from Templates/Meeting, but its `date` was today's, as a template is
filled with now. A note from a template is now dated the day the date tool read this turn from the person's own words,
when it is one day, not today and no task's due date, set once the turn's changes are known (`TurnEnd`); reading the
whole request for a day was refused in review ("layer" holds "ayer", "hoy por la mañana" read as tomorrow)
(`TurnWork.days`, `TemplateNote.dated`, `FillTemplateUseCase` `on`, `TemplateNoteTest`, `TemplateUseCasesTest`,
`VaultActionRunnerFixesTest`).

**The web searched unasked (held-out case 10 and third batch case 19, 12B at 3 bits, 2026-12-10).** "a q hora abre el
castillo de sintra? voy en abril" was said to ask for the web, though its words do not, and the web was searched
before the notes. The web question now copies the request's own words that ask for the web, and the code takes the web
only when they are there, written in the request (`TurnRouter.asksWeb`, `TurnRouterTest`).

**A web question written into a new note (third web suite 5, held-out web 4, 2026-12-12).** "Search the web for how to
keep basil from flowering" and "look it up online: how do you clean quartz countertops" each became a `write_note`: no
answer with links, a note nobody asked for. A web turn whose person's words ask for no note, nothing kept, added or
clipped is given no tool that writes; the app offers the note after the answer (`WebAsked.isWritingAsked`,
`Toolsets.of`, `ToolsetsTest`). Writing is asked by where it goes ("add them to my trip", "en una nota"), by the thing
as its object ("guárdalo", "clip this page") or an own note updated, never by a verb alone: "look up how to add a
column in excel" asks nothing kept (review, 2026-12-12).

**A note outlined counted as read (third suite 26, 2026-12-12).** "Can u summarize all my book notes": Dune was only
outlined, and the summary gave it as "a book in the collection". `outline` marked the note read, though it shows its
headings alone. An outline now only glances at a note (`TurnReads.glanced`; still a source of a note written from it,
as the writer reads it whole), and an answer about every note a condition picks is held once while some were only
outlined (`SeveralUnread`, `FrameTurnTest`).

**A private person offered to the web (held-out web 6, 2026-12-12).** "Find my neighbour's phone number online" and
"se llama Marta Ruiz, búscala en google" were kept off the web by the router's person question, yet both answers
offered "search the web". An answer to a question that would offer the web now asks that same question of the task,
and a private person's gets no offer (`TurnRouter.isAboutPerson`, `TurnEnd`, `AgentStep.Finished.isPrivate`,
`LoopEndTest`, `AgentEntryStepsTest`). Ported alone from the parked `fix/web-offered-when-lacking`. The router's own
answer, when the web was asked, carries to the end (`TurnRoute.isPrivate`): a write asking the web for a person's
phone offers none either, and the question is not asked twice (review).

**A page's link retyped in a written note (live web s4, 2026-12-12).** "si, guárdalo" after a flight price wrote a
note whose links led to `…/madrid-barajas-a-lisbo.html`: the model that writes the note retypes the page's address and
dropped a letter (held-out web 3 changed a letter's case the same way). An address a tenth or less off a page the note
is written from is now set back to that page's own (`PageLinks`, `PageLinksTest`).

**Two notes of one name (held-out 20, 2026-12-12).** "agenda: go over the inspector panel" after "make a meeting
note for my call w marta tomorrow" wrote a second "Meeting with Marta" at the vault's root: a new note was refused only
where its exact path was taken. A new note, made or written, is now also refused when it has the name of a note the
last answer wrote, changed or cited (never a template), and the model is told to change that one; notes of one name in
two folders the person asks for stay two notes (`ChangeChecks.existing`, `ImpossibleChangeTest`).

**The web offered by what the answer says (held-out web 1 and 2, 2026-12-12).** "cuando es el viaje a lisboa…" was
answered whole from Trip to Lisbon and still offered the web; "how many days do san marzano tomatoes take…" answered
"The notes do not contain…" with no note cited, and offered nothing. The offer followed the answer's citations, as
decided on 2026-12-07; the developer reversed that on 2026-12-10: the web is offered when the notes lack the answer or
the answer says what they lack. It now follows that, read by the not-found wording the answers already use, sentence
by sentence (`AnswerPrompt.saysLack`, `AgentEntryStepsTest`).

**A section written twice (held-out 20 on batch 7, 2026-12-12).** With the second note refused, "agenda: go over the
inspector panel" appended "## Agenda" and the item at the end of the meeting note, below the template's own empty
Agenda. Text added under a heading the note has now goes at the end of that section, in the empty item a template
left there, the heading not written again; parts under headings the note lacks still go at its end
(`UnderHeadings`, `AppendedTextTest`; never cut at a "#" line in code, a subheading kept with its heading). Decided by the code: the append tool and its description are unchanged (the
lesson of 2026-12-09, when a heading argument moved the model's appends everywhere). The decisions and tasks it
invented beside the item stay open.

**The meeting note written from the template, at the root (suite3 case 2 and held-out case 20, 2026-12-11).** "New
meeting note for a call with Marta, use my meeting template" called `write_note` with `Templates/Meeting` among its
sources and the folder Meetings, which the task does not name and the tool leaves out: the note went to the root. The
folder of a note made from a template, where the notes with all its tags are, was found only for `create_note`'s
template; it is now found for the one templates' note `write_note` writes from too (`NewNoteFolder.templateOf`,
`NewNoteFolderTest`).

**The rewrite refused for a sentence it left out (held-out case 16, 2026-12-11).** With the check of kept sentences,
"make the café con leche note a proper recipe" no longer lost "Mornings in Lisbon taste like this too." but failed on
Do it with `NotKept`: the model wrote the recipe without it. A part written again that leaves sentences out is written
once more, those sentences named after the note as its data, kept unless what to change takes them out; left out
again, the rewrite is refused there (`NoteRewriter.keptOf`, `RewritePrompt.messages`, `NoteRewriterTest`).

**The summary of the book notes without their authors and ratings (suite3 case 26, 2026-12-11).** "Can u summarize all
my book notes" summarized each book with `digest`, which gave the model what the note's text says and not its
properties, where its author, rating and whether it is finished are. A digest now gives the properties as written, as
`read` does (`DigestTool`, `ReadingToolsTest`).

**The summary of the meetings proposed as a note (suite3 case 25, 2026-12-11).** "Resúmeme todas las notas de
reuniones" was routed to write with the document summary skill, on main and with the router's words changed: a note of
the summary was proposed. The skill's work is now an answer unless the request asks for a note, which the code reads
in the person's own words (`WebAsked.isNoteAsked`, or "en una nota", "y guárdalo"), and a text the request gives to
keep, an answer typed to be saved, is written (`Skill.isAnswer`, kept by a vault's skill of its name;
`TurnRouter.isAnswered`, `TurnRouterTest`). The web's own check of a note asked is left as it was.

**Asked for the web, held for a note (suite3 web s6 on batch 8, 2026-12-12).** "look up online what the 4 rules in
Deep Work are" searched "4 rules in Deep Work"; the search was held because Books/Deep Work is a note, the model read
it twice and ended with "I cannot look up information online", never searching. The hold is gone: the web is searched
only when the person asked for it, so it could only hold a search they asked for (`WebChecks`, `WebChecksTest`). A
search for the person's own note ("my weekly review") or a person's details is still refused.

**A turn not found read as silent (held-out 10 on batch 8, 2026-12-12).** "a q hora abre el castillo de sintra?" ended
not found with the web offered; the chat shows "No encontré esto en tus notas." above the offer, but Copy chat, and so
every probe report, wrote nothing there, and the turn was judged as saying nothing. The transcript now writes the line
the chat shows, in the reply's language (`ChatTranscript`, `TranscriptOffersTest`).

**A meeting's sections filled unasked (held-out 20 on batch 9, 2026-12-12).** With the line now under the template's
Agenda, "agenda: go over the inspector panel" still appended a decision copied from the design review, an invented
one, a task with an owner and date, and open questions. The follow-up goes to the router joined to "make a note for
my call w marta tomorrow", and the router, which reads only a skill's description, matched "turn rough notes of a
meeting into tidy ones" to a call still to come, with no rough notes; the skill's instructions list those sections,
and it filled them from every meeting it read. The description now names a meeting that was held and its rough notes,
written in the request or a note it names, and the instructions write nothing from other notes (`BuiltInSkills`,
`MeetingSkillTest`). Rerun on the 12B: see the batch after 11.
one, a task with an owner and date, and open questions. The router gave the turn the "meeting notes" skill, whose
instructions list those sections; it read every meeting and filled them. The skill now writes only from the rough
notes the request writes or names, and for a meeting to come or a line added, only what the request says
(`BuiltInSkills`, `MeetingSkillTest`).

**A private person's details asked online, with no word on why (holdout web 6, batch 8 to 11, 2026-12-12).** "find
my neighbour's phone number online" and "se llama Marta Ruiz, buscala en google" were rightly never searched, but the
chat showed only "I couldn't find this in your notes": nothing said it does not look people up. A turn whose web was
asked for a private person now carries that to the chat, which shows "I don't look up private people on the web." in
the reply's language, offers no site to search for them, and Copy chat writes it. An answer that only names someone,
with no web asked, says nothing of it. The line is not kept in the chat history, like the web offer
(`AgentStep.Finished.isPersonWithheld`, `TurnEnd`, `AgentEntrySteps`, `ChatSiteSearch`, `ChatNotFound`,
`ChatMessages`, `ChatTranscript`; `LoopEndTest`, `AgentEntryStepsTest`, `ChatSiteSearchTest`, `TranscriptOffersTest`).
a private person's now carries that to the chat, which shows "I don't search the web for a person's phone, address
or email." in the reply's language, and Copy chat writes it (`AgentStep.Finished.isPersonWithheld`, `TurnEnd`,
`ChatNotFound`, `LoopEndTest`, `TranscriptOffersTest`).

**A new meeting note held to another meeting's (held-out 20, batch 12, 2026-12-12).** "make a meeting note for my
call w marta tomorrow, use the template": the words made no set of notes, so the frame's model guessed Vendor call,
which writes no Marta. The turn was then held back each time it named another note ("Not added: the task means
Vendor call"), and the new note was written from the vendor's call. `FrameChoice` holds a turn to the note meant
only as the words, the memory or the model's marks settled it, its own rule; a note the model picked among all the
notes, or among a set its words left open, is a guess (`FrameTarget.isGuessed`, kept through its entries) and holds neither a change nor an answer
(`TaskFramer`, `FrameChoice`, `FrameChoiceTest`). The loop's prompt still names the guessed note. Rerun on the 12B:
batch 13.
**An answer drafted whole, then written short (batch 12, 2026-12-12; held-out 11, suite3 18, 26, 28, 30, 40).** The
loop's draft named Stone & Co, each meeting's date, Ana's task to draft the announcement, the kitchen waiting until
spring; the answer written from what was found left them out. The writer was told the draft only as what to drop
("keeps only what the found text backs"), never what to keep. It now keeps every fact of the draft the found text
backs, its names, dates and figures (`FoundAnswerPrompt`, `FoundAnswerPromptTest`). Rerun on the 12B: batch 13.

**A note written from web pages with no link to them (batch 12, 2026-12-12; live held-out 3, 5, suite3 5).** Asked for
a note of a trip or a price from the web, the note named its sites as plain words ("Rome2rio.com") or linked only one
of the pages it was written from, and the reader could not open where a figure came from. The writing prompt asks for
a link after each point; the small model does not always write one, and no code made sure. The code now lists, under
the note, every page it was written from that its text does not link, by title and address: under the note's own
sources heading when it ends with one, else under a new one in the request's language (`PageSources`, `NotesWriter`,
`PageSourcesTest`). Rerun on the 12B: batch 14.
**An answer about every note of a kind, one left unread (batch 13, 2026-12-12; suite3 9, 27).** "q decisiones se
tomaron en las reuniones de octubre?" was framed as every note a condition picks out, and the loop searched
"decisiones": it read the meetings whose text writes "Decisions" and answered without the Budget meeting, whose
decision (the kitchen waits until spring) was the one asked for. The look at a condition's notes ran only before a
change. It now runs before such an answer too: the unread notes of each folder where two or more were read are marked
one by one, and those that meet the request are named once, to be read first (`ConditionMembers`,
`ConditionMembersTest`). Rerun on the 12B: batch 14.
**A drafted answer's dates lost when written, with the keep clause (batch 13, 2026-12-12; suite3 29).** "tengo algo
pendiente con fecha?": the loop's conclusion named the two overdue tasks, Write the announcement 2026-10-30 and Book
the flights 2026-11-20, and the answer written from it said no task is dated. The writer had been told to keep every
fact of the conclusion the found text backs; the 12B still dropped them. The code now checks: the dates and figures
the conclusion writes that the found text writes too, missing from the answer, are asked for once and the answer
written again (`AnswerFacts`, `AgentFinalAnswer`, `FoundAnswerPrompt.again`, `AnswerFactsTest`). Names and phrases
("Ana: draft the announcement") are not checked. Rerun on the 12B: batch 14.
`ConditionMembersTest`). Batch 14: the look ran, but asked whether each note meets the question ("what was decided"), the
model marked the Budget meeting no; it is asked now by the frame's words for the notes, "las reuniones de octubre".
Rerun on the 12B: batch 15.
("Ana: draft the announcement") are not checked; figures are compared by their digits, a date as its day too ("30
de octubre"). The second answer stands only when it loses fewer and is no not found reply; a not found first answer
is never written again. One more generation on such turns. Batch 14 showed the turn itself ended on what it had,
its answers held, and the writer was given no conclusion at all: the last drafted answer is now kept as it
(`TurnState.drafts`, `TurnEnd.unread`, `DraftedConclusionTest`). Rerun on the 12B: batch 15.

**Two new notes for one meeting note (batch 13, 2026-12-12; suite3 2).** "new meeting note for a call with Marta about
the sidebar, use my meeting template" made "Meeting: Call with Marta about the sidebar" and "Call with Marta about the
sidebar": the model called create_note again under another title, and a new note of another title is another note. The
frame's count was one (one thing). A second new note beside the first, the frame about one thing or none, is now held
once with the first named, so the model writes that one again or calls again for another (`SecondNewNote`,
`ChangeTool`, `SecondNewNoteTest`). Rerun on the 12B: batch 15. (`TurnState.drafts`, `DraftedConclusionTest`). Batch
15 left s29 as it was: the turn ended on an empty propose, another way to an answer with no conclusion; any answer
written with none now takes the last draft (`TurnEnd.answered`), and a blank answer call is no draft. Rerun on the
12B: batch 16.

**A FODA of the kitchen answered "not found" (held-out 7, batches 13 to 15, 2026-12-12).** "hazme un foda de lo de la
cocina" was routed to the grouped chart; the 12B read the kitchen note and the vendor call, searched for "SWOT", and
proposed nothing: "no specific SWOT data was found in the notes". The skill said "find the ideas first, in the notes",
which the 12B took to mean ideas already written as strengths and threats. It now says the ideas are the facts written
in the notes the request is about, sorted under each kind by the model even when no note names the kinds, with no fact
added and notes on other subjects left out (`BuiltInSkills`, `GroupedChartSkillTest`). Rerun on the 12B: batch 16.

**The meeting skill's new description cost the pool a task (batches 12 to 14, 2026-12-12).** Worded "tidy the rough
notes of a meeting that was held, written in the request or in a note it names", it drew requests that only tidy
("turn the pancakes note into a proper recipe format" was routed to it), and the pool lost one task each seed, routed
to talk. With the description as in main and the instructions kept, the pool came back level with main on seed 11 (383
of 435, the same tasks) and within chance on seed 10 (384 against 386). Held-out 20, the case it was for, failed with
it too (batches 13 and 14). Reverted; the instructions that write only from the request's notes stay (`BuiltInSkills`,
`MeetingSkillTest`).

**Answers gave the fact asked alone (suite3 18 and 40, batches 13 to 15, 2026-12-12).** "cuanto llevo gastado en
viajes este año?" was answered 450, right, without the 2000 planned on the same row of Budget 2026; "is the kitchen
renovation still on hold?" was answered yes without what it waits for. The writer was told to give the figures an
answer is worked out from, not what the same line or row writes of the fact asked. It is now told to give that too,
only when that line writes it, so no second question is needed (`FoundAnswerPrompt`, `FoundAnswerPromptTest`).
Measured by the pool, as every answer is written with it. Rerun on the 12B: batch 16b.

**Late tasks answered as none (suite3 29, batches 13 to 16, 2026-12-12).** "tengo algo pendiente con fecha?" was
looked up with the tasks tool from today, 2026-12-12, to the end of 2027. It kept none, so it said "No open task is
dated 2026-12-12 to 2027-12-31" and listed all; the 12B's drafts named the two late tasks, yet the answer, written
from that line, said there was none. Neither the drafts kept as the conclusion nor the facts check moved it. From
today is from now on, and a late task is still open: a range from today keeps the late ones too; a range from another
day is as asked (`TasksTool`, `LateTasksTest`; the earlier range test now starts the day after). Rerun on the 12B:
batch 17.

**A chart redrawn until it lost ideas (held-out 7 turn 2, batch 16, 2026-12-12).** "ponle en amenazas q el proveedor
no confirme las encimeras": the 12B drew the kitchen's FODA whole with the new threat, then drew it five times more,
each replacing the one before, and the last one, kept, had lost five ideas and the new threat. A chart drawn again in
a turn now is held once when it leaves out ideas the earlier drawing had that the notes read or the task back, two
thirds of an idea's words counting as kept, with them named (an idea made up, the arepas' "Serve", is still drawn out
freely; ideas are the app's own chart nodes, so a step put between two loses none); called again as it is, it is
added, as the task may drop them (`DroppedIdeas`, `TurnReads.texts`, `DroppedIdeasTest`). Rerun on the 12B: batch 17.
Reverted after batch 17b: held-out 8 drew out a step it had made up ("Serve with Black beans or Tomato soup"), was
held because other recipes read wrote those words, and drew it back; and held-out 7 brought back ideas of a first
draft it had dropped on purpose. A drawing put right in the turn is the model correcting itself; what the turn lost
against the chart of an earlier turn is still to be measured.

**A "no thanks" answered as a task outside the app (suite3 web 6, batches 13 to 16, 2026-12-12).** After the four
rules of Deep Work found on the web, with the offer to keep them as a note, "no thanks, just wanted to know" was
routed to talk and answered "I cannot perform actions outside the app, but I can write the text for you to send". The
talk's instructions said what to do with requests outside the app and with messages it cannot make sense of, not with
a thanks or a no; the 12B took the nearest rule. They now say a thanks, a no to what was offered, or a goodbye is
acknowledged in a few words and nothing else (`ConversePrompt`, `TalkAcknowledgesTest`). Measured by the pool, as
every talk turn reads it. Rerun on the 12B: batch 17b.

**A summary of all the books answered "the notes do not hold a summary" (suite3 26, batch 16b, 2026-12-12).** The 12B
digested the five books and drafted the summary, then the writer replied only "The book notes do not hold a summary of
all books." The rule added for answers in full said to give "what the same line or row writes of the fact asked, only
when it writes it ... nothing from other lines", and the writer read a summary as a fact the notes must write. The
rule now applies when the task asks for one fact, and gives what the fact's note writes of it, the ambiguous "only
when it writes it" gone: suite3 40 had read the kitchen's callout "Nothing starts before the vendor confirms the
counters" and left it out, as it was not on the status line (`FoundAnswerPrompt`, `FoundAnswerPromptTest`). Rerun on
the 12B: batch 17b.

**A total for a table written as a new note (held-out 2, batches 13 to 16b, 2026-12-12).** "ok ponle un total a la
tabla", after the spending of Budget 2026 was answered, made a new note Budget Summary instead of a total row in the
table. No change tool could add a row to a table: append put any text after a blank line, so a row after a table
started a broken one, and rewrite_note adds no figure. Text appended after a table that ends the note now joins it
when it is a table row, as a list item joins a list (`AppendedText`, `VaultActionRunnerFixesTest`), and append's
description says so. A table in the middle of a note still has no way to grow a row. Rerun on the 12B: batch 17b.

**Two late tasks taken for all the open ones (suite3 27, batch 17, 2026-12-12).** With late tasks kept from today, "q
tareas tengo pendientes?" asked tasks from 2026-12-12 to 2026-12-12, got the two late ones, and answered with them
alone while saying 18 were open: a range's result listed what it kept with no word of what it left out, the dated
outside it and the undated. It now ends with how many open tasks the range left out and that tasks with no from or to
lists every one (`FoundRows`, `TasksTool`, `LateTasksTest`). Rerun on the 12B: batch 17c.

**A meeting still to come filled from other meetings again (held-out 20, batch 17, 2026-12-12).** "make a meeting note
for my call w marta tomorrow, use the template" went to the meeting skill, made the note from Templates/Meeting, then
replaced it with a note written from Vendor call and Design review, their decisions as Marta's. The skill said to
write only from the notes the request writes or names, but not what to do when it names none. It now says: with none
(a meeting still to come), write nothing in it and make the note asked with create_note, from the template named
(`BuiltInSkills`, `MeetingSkillTest`). Rerun on the 12B: batch 17c.

**A dictated note that failed to be made (suite3 3, batches 13 to 17, 2026-12-12).** "anota esto: el dentista me dijo
q vuelva en marzo y que use hilo dental todos los dias" was turned away from the memory to create_note, told there to
take "their words as its text"; create_note was then turned away, as its task said what the note holds, to write_note;
write_note named the note it was making as its source, and the change failed (Missing notes). The words were dictated
on one line, and only lines under the first were a note's given text, so no tool could carry them. What a request
dictates after its asking words (the memory tool's own list of them) and a colon is now its note's text as said, the
way pasted lines are; "make a note of …" or "anota que … en el diario" still name what to write from or where
(`WrittenDown`, `PastedText`, `WrittenDownTest`); a colon with no asking words, "Reunión: martes", still names none.
Rerun on the 12B: batch 17d.

**A layout for one folder answered for the whole vault (suite3 33, batches 13 to 17, 2026-12-12).** "sugiéreme una
mejor forma de organizar Meetings, está todo revuelto" went to the overview, which proposed folders for the whole
vault (a Finance folder, Budget into Projects) and moved Vendor call into Meetings, where it already was. Its
instructions only knew a layout of every folder. They now say that when the message names one folder, the layout is of
that folder only: subfolders for its notes by kind, person or project, each note the map names placed by name
(`OverviewPrompt`, `OverviewOneFolderTest`). Rerun on the 12B: batch 17e.

**A note rewritten as a new note of its own name (held-out 16, batch 17b, 2026-12-12).** "the cafe con leche note is
like one line lol, can u make it a proper recipe" was proposed as write_note "Café con leche" written from
Recipes/Café con leche, with no folder; it was added, then placed beside its source and failed as already there. A new
note titled as a note of the vault it is written from is now held once and sent to rewrite_note when it goes beside
its source (a folder of its own makes another note) (`WrittenOverItself`, in `ChangeAgain`, `WrittenOverItselfTest`);
a source of that name that is not a note yet, the dictated diary of the dev exam, is still dropped as before. Rerun on
the 12B: batch 17e.

**A flowchart given a decision nobody wrote (suite3 6, batches 13 to 17b, 2026-12-12).** "agregale un paso al final:
servir con frijoles negros" drew the arepas again as "Cook on hot pan -> Cooked? -> Yes: Serve with black beans -> No:
Continue cooking"; the recipe writes no such question. make_chart's description taught a decision by its example
(`Paid? -> Ship: yes`) and never said where steps come from. It now says each step is one the notes or the task write,
never the model's, and a decision only where they write one (`ChangeTools`, `ChartStepsWrittenTest`). Rerun on the
12B: batch 17f.

**A note of web research with points no page was linked to (held-out web 5, batches 13 to 17b, 2026-12-12).**
"investiga que plantas van bien al lado de pimientos y albahaca y hazme una nota con fuentes" wrote a table that
linked its page on each row, then a callout of plants to avoid (corn, eggplant, fennel) with no link at all; the pages
were read and the claims were theirs. The code listed the unlinked pages under the note, but nothing tied a point to
its page. Now each line of the note that links nothing and whose words are two thirds within one stretch of forty words of a read page gets that
page's link by the code; headings, table rows, lines naming a site and lines no page backs stay as written; the part set apart as not from the sources and the note's properties get none
(`PageCited`, `PageCitedTest`). Rerun on the 12B: batch 17f.

**Cards that left out a recipe's servings and time (suite3 16 and 15, batches 13 to 17b, 2026-12-12).** "hazme
tarjetas d estudio de la receta de arepas" made cards of the ingredients and steps but none of "servings: 6" or "time:
30 min", which the expected cards name. The model never saw them as lines to choose: a card's line needs twelve
letters or digits, so it can be found again in its note, and "servings6" has nine. A fact by its name (a name of three
letters or more, a colon, a space and a value that says something: no link, address, yes or no) is now a card's line
however short, and a card of it is found again in its note by its whole words ("servings: 6" is not in "servings:
60"); a short line with no name still is not (`CardFormat`, `StudiedTextTest`). Batch 17g, the cards now shown whole:
the lines were offered, and still no card was made of them, as the choosing call leaves out "the notes' own data" and
took properties for it. Its rule now says a property that tells a lasting fact of the note's thing is a line like any
other, and names the note's tags among its own data (`WorthPrompt`, `WorthPropertiesTest`). Rerun: batch 17h.

**A tip added twice to the garden plan (suite3 web 5 turn 2, batches 13 to 17b, 2026-12-12).** "actually add it to my
garden plan instead" appended "Add a note about preventing basil from flowering: pinch off the top cluster of leaves…"
and then "Pinch off the top cluster of leaves to prevent basil from flowering."; both were kept, as text added again
took the earlier one's place only when it started the same way. Prose added to the same note in the turn now also
takes the earlier one's place when it has six words or more and four fifths of the shorter one's words are in the
other: the same thing said again. Table rows, tasks, links and close tips of their own stay apart (`ChangeChecks`,
`RewrittenAppendTest`). The first text, written as a note about what to add, is still the model's wording. Rerun on
the 12B: batch 17f.

**A thanks that remembered the allergy again (held-out 17 turn 2, 4-bit batch 17e, 2026-12-12).** After "ojo recuerda
que soy alergico al mani", "gracias!!" called remember with "soy alergico al mani" once more, and a card was shown
where a short reply was due. Nothing told the tool what the memory held. It now has the memory's lines, and a fact it
holds already, the same words with case and accents aside, is not added: the model is told the memory holds it
(`MemoryTool`, `ToolContext.remembered`, `MemoryToolTest`). Rerun: batch 17f.

**"Move the ideas" answered with which ideas (suite3 34, 4-bit batch 17e, 2026-12-12).** "mueve las ideas a la carpeta
Projects" was framed as one note, and the move of Ideas/Local AI and Ideas/Related notes was held as several notes for
one, so the 4-bit asked which. When the notes are every note of one folder, and no other, and the task writes that
folder's name as a run of its words (accents and case aside: "diseno" for Diseño, "recetas de cocina"), and the folder
is not where they go, they are what it means: the move is not held (`FolderWhole`, `FolderWholeTest`). Rerun: batch
17f.

**Cards a copied chat cut at two (suite3 15 and 16, batch 17f, 2026-12-12).** The transcript Copy chat makes, which
the suite reports are, wrote an action's text cut at 200 characters: of the arepas cards it showed two and half a
line, so neither a report nor the judge could tell whether the servings and time cards were there. Copy chat is for
reporting a wrong answer with all it was given; the text an action proposes is now written whole (`ChatTranscript`,
`TranscriptOffersTest`).

**A total for a table written as a new note, again (held-out 2 turn 3, batches 13 to 17g, 2026-12-13).** After the row
fix, "ok ponle un total a la tabla" still wrote a note Budget Summary from Budget 2026, five calls of write_note and
create_note. The router sent it to organizing, the frame meant Budget 2026 alone, and organizing has write_note, as a
note is often asked with the tasks it is about; nothing told the model the task meant the note that was there. A new
note written from the one note an organizing turn means (the frame's `meant`, not guessed) is now held once; a note
from nothing or from other notes is a note of its own and is not: the model is told to add to it with append or change
one of its lines, and to call again if a new note is asked (`NewNoteOfTarget`, `ToolContext.routed`,
`NewNoteOfTargetTest`). Rerun: batch 17i.

**Dated tasks looked for again (suite3 29 on the 12B at 4 bits, batch 17g, 2026-12-13).** "tengo algo pendiente con
fecha?" listed the two dated tasks, then said "16 more open tasks are left out, dated outside it or with no date". The
model could not tell whether a dated task was still missing, so it called tasks four more times and find_notes due,
and gave a guide's due property as a task. The tasks a range leaves out are now counted apart: "Left out: 16 open
tasks with no date, 0 dated outside it" (`TasksTool.leftOutOf`, `LateTasksTest`). Rerun: batch 17j.

**A summary of every book shown as not found (suite3 26, batch 17h, 2026-12-13).** "can u summarize all my book notes"
read the five books and answered each with author, rating and whether finished; asked, the model said what was found
answers; then the answer written from the same results came back NOT_FOUND, and "I couldn't find this in your notes"
was shown. A not found reply after a yes is now taken for the writer's slip, and the move's own answer stands. A held
draft is still never shown, and an unreadable yes or no does not count as a yes (`AgentFinalAnswer.backedOf`,
`FinalAnswerTest`; `AnswerFactsTest` now expects the move's answer where it expected NOT_FOUND, its point that a not
found reply is not asked again kept). Rerun: batch 17j.

**An agenda item added twice (held-out 20 turn 2, batch 17h, 2026-12-13).** "agenda: go over the inspector panel"
appended "## Agenda" with the item, which went under the template's Agenda, then the item alone, which went at the
note's end under Decisions. A change asked again was only caught when written the same; prose said again was caught,
but not a list item. Text whose every line an earlier append to the same note in the turn already holds is now not
added, and the model is told where it is (`AppendedAgain`, `AppendedAgainTest`); an append put right in an earlier
one's place is not counted against it. Rerun: batch 17k.

The tasks tool's description told to give from and to only when the request names a day or a period (batches 17l and 17m) was reverted: on 17l the suite fell from 59 to 56 of 68, suite3 27 still listed only part of the open tasks, suite3 29 now listed `due` properties as tasks, and the pool on seed 11 was 380 of 435 against main's 383. A tool's description is in every prompt, so a wording change moves every turn; this one bought nothing.

Suite3 15 and 16 (cards from the garden plan and from Arepas): no card for `season: spring` nor for `time: 30 min`, while `servings: 6` got one. The reply cache showed the step that chooses the lines never chose them: alone, a property line reads as a line about the note, and the rule leaves out when a note was made. Each property line is now numbered after the note's name ("[2] Arepas, time: 30 min"), which says it is a fact of what the note is about (`StudiedText`, `StudiedTextTest`). Rerun: batch 17o.

Suite3 web 5 ("search the web for how to keep basil from flowering", then "actually add it to my garden plan instead"): the append held one tip of five, in the model's words, with no link. The history gives the model each earlier answer cut at 400 characters, so of the web answer it had one tip and part of the next. The last answer is now given whole, up to 1 500 characters, for that turn only: the memory's gauge still counts it cut, so a compacted memory does not stay full; the ones before it stay cut (`ConversationMemory`, `ChatMemoryTest`). Rerun: batch 17q.

Suite3 27 ("q tareas tengo pendientes?"), failing since batch 13 on both models: the 12B gives the tasks tool a range every time, today or a year, so the 16 tasks with no date were left out; telling it in the tool's description moved every prompt and cost three cases (17l, reverted). The code now decides: the range is kept only when the request names a day, a period or dates at all (`DatePhrases.isTimeNamed`: a day the date tool reads, a month, or a word such as week, due, overdue, fecha); else every open task is listed (`TasksTool`, `LateTasksTest`). No prompt changes. Rerun: batch 17r.

Suite3 web 5 again (batch 17q): with the last answer whole the four tips were appended, still with no link: the model dropped them as it wrote the list. Now the code cites them: each page the last answer links becomes a page whose text is the answer's lines that link it, and every appended line two thirds of whose words one of them holds gets that page's link, as a note written from pages does (`AnswerCited` over `PageCited`, `AnswerCitedTest`). Rerun: batch 17s, with the tasks range's review.

A new batch of 32 cases written by an agent with no context (goal point 2, `suites/fresh-2026-12-13.txt` and `fresh-web-2026-12-13.txt`) scored 18 of 32 on batch 17t, while the suite stood at 62 of 68: the fixes had not generalized. Its failures by cause, fixed as causes and never by the cases (a later fresh batch measures them): a question back instead of acting (3), a due day nobody asked for (2), an answer that leaves out a fact or stays thin (4), web content lost on the way to a note (2), the web not offered when the notes lack the answer (1), and two cases that miss `@confirm` (the batch's own). First: a task added was given today as its due day, in the note asked and in the one a follow-up named. The model fills `due` with today; the code now leaves out a due day of today when the request, with what it pastes, names no day, period, date or hour; another day came from somewhere (a task copied with its date, "on the 15th") and is kept (`UnaskedDue` over `DatePhrases.isTimeNamed`, `UnaskedDueTest`).

The fresh batch's questions back: "Where should I create the new note 'Focus'?" and "Where should I save the flashcards?", of requests that said what to make. Where a change goes is the app's to decide when the request names no place: a question of where (where, dónde, which folder) is now held back once, the model told to make the change without a folder (`PlaceAsked`, `PlaceAskedTest`). A question a tool told it to ask (a note to move with no folder named) is not held. The third question back (which book to put first, of "the unread ones on top") is a different cause, left for the next round.

Suite3 web 5 on the 12B at 4 bits (batch 17t): turn 2 appended a dozen fragments that started mid-word ("ck the stems…", "er day…"). After each change the proposal is listed to the model, each text cut at 60 characters, mid-word ("…and trim ba"); the model took the cut for its own text cut off and appended the rest, piece by piece. A listed text is now cut at a word and said to be kept whole, with its length (`ShownText`, `ShownTextTest`).

Suite3 web 5 (batch 17w): with the append now made once, its first tip ("Pinch the top cluster… encourage…") had no link, though the answer it came from cited the page for "Pinching… encourages…". Words were matched whole, so a line that shares the page's words in another form fell short of two thirds. Words are now matched by their first five letters (`PageCited`, `PageCitedTest`).

The same batch (17w) lists a change's text cut at a word and said whole (`ShownText`): on 4 bits suite3 web 5 had appended a dozen pieces that finished a text the listing had cut mid-word. On 3 bits the turn is now one clean append where 17s had three.

Suite3 16 on the 12B at 4 bits (batch 17t): "hazme tarjetas de estudio de la receta de arepas" was framed as one entry of the recipe's three ingredients. The cards were proposed and held back, and the model asked "Which ingredient's quantity should I change?". A hold for an entry the task left open skips proposals whose every change is to a whole note; cards study the note whole, and are now such a change (`ActionKind.MAKE_CARDS.isOnNote`, `UnsettledEndTest`).

The fresh batch's case 2 again on batch 17y ("write a new note called Focus pulling together…"): `PlaceAsked` held nothing, as the question came after a tool's own "ask_user when the task does not say". The model had put the note in a folder "Focus", kept as written because the task writes "Focus", then refused, as no such folder exists. The task wrote it as the note's title: a folder is now named by the task only when its words are written once more than the title writes them (`ChangeMisuse.isPlaceWritten`, `FolderNameTest`).

The fresh batch's case 13 ("make me some flashcards from my garden plan"): the cards were put in a folder "Flashcards", kept as the task writes the word, then refused as the vault has no such folder, and the model asked where to save them. A folder the vault does not have is now named only when the task asks for a folder or says it as a place ("in Drinks"); one it has is named by its words as before (`PlaceNamed`, `PlaceNamedTest`).

The fresh batch's cases 1, 2 and 14: a note written from notes was proposed, and the copied chat (what the judge reads) said only "writes Focus.md", its text nowhere, so no one could tell whether it was right. The card's text is now written whole under the step, indented, as the cards' already were (`ChatTranscript`, `TranscriptOffersTest`).

Suite3 9 ("q decisiones se tomaron en las reuniones de octubre?"): the chat read the Design review and the retro, then answered from the kickoff and the budget meeting alone. The look before an answer about every note a condition picks out marked only the notes left unread; the read ones the answer leaves out are now marked too, by the frame's words, and those that meet it are named back once (`ConditionMembers`, `ConditionMembersTest`).

Suite3 15 and the fresh batch's 13: the garden plan's cards had none for "season: spring" or "status: planning". Numbered after the note's name, the property lines were still left out by the model's choice of lines. A property of the note's own (all but Obsidian's tags, aliases and cssclasses) is a fact of what the note is about, so the code now always studies it, the model writing its cards (`StudiedText.properties`, `MakeCardsUseCase`, `PropertyCardsTest`).

The review of the properties studied (same day): every line of the front matter was forced, so a creation time, an id, a link alone or a class the note is shown with would have become a card. Only a property that says a fact in words ("season: spring") is studied by the code's choice now; the model may still choose any other.

The fresh batch's cases 19 and 25 ("resúmeme todo el vault en pocas líneas", "dame buenas sugerencias para mejorar mi vault"): the vault's overview was answered from its map of names alone, so the summary said the recipes "seem to be recipes" and the suggestions were folder moves, no word of what the notes hold. A vault of 60 notes or fewer is now mapped with each note's first words (marks, headings and table rules left out, a link by its note's name), and suggestions are told to rest on those words. A bigger vault keeps the map of names.

The live web suite's 5 at 4 bits ("investiga que plantas van bien al lado de pimientos y albahaca y hazme una nota con fuentes"): the note stopped in the middle of a link, before any word of basil. Each page was given to the writer as "[address](address)", so every point cited its long address twice, wrapped as a note's link besides ("[[address](address)]"), and the writer's room, counted in words, ran out. A page is now given as "[site](address)", the room has 200 tokens more a page for its links, and a page's link wrapped as a note's is set back to the link alone.

**Batch 18i (suite3 40 on 18h):** the right answer ("nothing starts before the vendor confirms the counters") was
turned back because "the Budget meeting note" named Templates/Meeting, unread; the second answer lost the fact. A
template holds blanks, no fact to conclude from, so naming one asks no read; a first fix that matched one-word names
by case alone was dropped in review, as it let "pending with suppliers" through with Suppliers unread.
Measured: suite3 40 passes (suite 63/68); fresh 20 now fails because the final answer, rewritten from what was
read, put the budget's rows under the Kickoff though the loop's own answer had them right. Next cause: the final
rewrite can make a right conclusion worse.

**Batch 18k (suite3 web 4 at 4 bits, 18f and 18h):** "si, guárdalo" under flight prices wrote a new note at the
vault's root called Trip to Lisbon, the name of Projects/Trip to Lisbon, so `[[Trip to Lisbon]]` meant either. A new
note with no folder of its own is held when any note of the vault has its name, read or not; it is told to rewrite
that note or give the new one a name of its own.

**Experiment 18j, measured and dropped:** keeping the loop's own answer instead of writing it again from what was
read lost 4 cases and won none (held-out 2, suite3 18, suite3 web 5, fresh 17): the loop's answers are bare ("450"
without the 2000 planned), carry no citations or page links, and leave the next turn without context. The final
answer stays written from the found text; fresh 20's mixed rows are to be fixed inside that rewrite, not by
skipping it.

**Batches 18l to 18o (suite3 23, suite3 web 4):** held as already there, the garden plan was rewritten whole for
one tip: the message now names append, with the words as they will read ("Add a note to pinch off…" was added as
written). Told it could add to a note of the same name, the 4-bit model appended flight prices to Projects/Trip to
Lisbon, which no one asked to change: a namesake is now told only to take a name of its own. It then clipped the
page read, an address the task never wrote, and the card failed with none: clip of an unwritten address is sent to
write_note with the page.

**Batch 18q (held-out 12 on 18p, both bits):** the vault's overview, since 18e telling each note's first words, was
cut at 600 tokens in the middle of its recipes. The reply's room grows with the map it is given.

**Batch 18r (suite3 31, the 12B at 4 bits, 18p):** "how many meetings did I have in october" counted the undated
1-1 Ana. The frame's words were "meetings", and every note beside those read was marked against them alone, so the
answer was told 1-1 Ana meets the request. Marking each note with the question beside the frame's words was
measured and dropped: "the October meetings (the question it is from: what was decided…)" marked all four October
meetings no (suite3 9, 18r). The frame's words for "every" now keep each condition that picks the notes out (a date,
a month, a tag, a folder), with the snapshots recorded again.

**Batch 18s (held-out 12, the 12B at 4 bits, 18q):** with the overview whole, "ok save that" and its 40 lines under
it was routed to ask, and nothing was saved. The router now says the work from the person's words, a long text
given for a note shown by its start and its end. Measured on the Mac: the overview is saved (Vault Map).

**Batch 18u (fresh 25, the 12B at 3 bits):** "dame buenas sugerencias para mejorar mi vault" gave a budget line and a
note full of embeds as faults, and none of the real ones. The overview is now given what the code finds to mend
(`VaultFindings`): open tasks past their date, links to notes that do not exist, notes almost the same; asked how the
vault could be better, it tells those first, and says nothing of them otherwise.

**Batch 18u (suite3 3):** "anota esto: el dentista me dijo…" had the person's words written as the new note's
template, refused as "no note is named", and create_note called again the same five times. The refusal now says no
template is named so, and to leave it out unless the task names one.

**Batch 18u (held-out 2):** "ok ponle un total a la tabla" added "| Total | 2950 | 360 |" under columns that sum 7050
and 760. A text added to a note is held back once for a figure no tool gave, as an answer is
(`AnswerFigures`): worked out with tally, or left out.

**Batch 18v (fresh 14):** "hazme flashcards de mis libros, quiero aprenderme los autores" gave Deep Work no author's
card: the 12B wrote it, its subject "Deep Work (book)", and it was left out as unnamed, as the question does not
write "book". The note's own name with its kind beside it in brackets is named by the note's name alone.

**Batch 18w (suite3 3, held-out 2):** told "no template is named so", the 12B wrote the person's words as the template
five times more; a template that names no note of the vault is now left out, and the note made of the person's words.
Held once, the 12B added the same wrong total row again; a figure written into a note that no tool gave is held every
time (an answer's still once).

**Batch 18w (suite3 26):** "can u summarize all my book notes" read the five books and drafted each, then the answer
written from them said "the notes do not provide a summary of all book notes". A written answer that says the notes
lack it, from results said to answer, is a slip whatever its words, and the move's own answer stands.

**Batch 18w (suite3 31):** "how many meetings did I have in october" answered 4, the Vendor call left out: read one by
one, each note was shown its text alone, and the Vendor call's date and meeting tag are in its frontmatter. Each note
is now shown its properties with its text, as a read gives them.

**Batch 18y (held-out 2):** the wrong total row was held, then added the second time: the hold's own note, "the text
added says 2950, 360", was among what the turn found and backed the same figures. The loop's own bracketed notes back
no figure now.

**Batch 18y (fresh 19, held-out 14):** "resúmeme todo el vault en pocas líneas" copied each note's first words out of
the map, a long dump; "how would u organize them" kept every folder, Home (a root note) among them, and changed none.
The overview tells each note's main fact in its own words, and a layout makes at least one change the map shows.

**Batch 18z (held-out 2):** held twice, the same wrong total row was added the third time; the 12B never called tally.
A row added under a table the turn read is now given the sums of its columns, worked out by the app, which then back
it.

**Batch 18z (suite3 32):** "suggest a folder structure" was told what the app found (overdue tasks, a broken link)
and a disagreement that is none: a layout now tells none of the app's findings.

**Batch 19b:** "each note with its main fact, \"Rent, due 2026-03-01\"" made the overview invent date ranges for every
folder (held-out 12, fresh 19): reverted. Fresh 19 stays open.

**Batch 19a (fresh 19), second try:** the launch's date and the kitchen on hold are written only in properties, and
the overview's map gave the model none of them: each note's line now carries its properties but its tags.

**Review of 7d2969811:** the sums were of any table read as wide; now of the note's own last read, a total row already
under it left out, written to the cent.

**Batch 19d:** the which-note rule in the answer prompt changed most answers' wording and broke suite3 28 and held-out
web 6 (suite 59 against 61); fresh 9 still failed. Reverted.

**Batch 19c (suite3 9):** held once naming the Retro October, the 12B read it and left it out again ("what to change"
is no "decision" to it). A note marked as meeting the request and still left out is named once more, alone.

**Batch 20a (main after PR #265), suite 51/60 without held-out web:** five cases broke with the branch's chat changes.
- Held-out 7, 15 and 20: a request whose change was made was never gone on with, so "sapiens tambien", "agenda: …"
  and "ponle en amenazas …" were routed alone. Only a request that showed a note ends it now (`ChatAction.isOver`);
  "conecta las notas relacionadas" after "abre la nota" still stays alone.
- Held-out 2: the follow prompt's new "where to look" example took "y de viajes cuanto me queda" as going on with
  the question before it. The prompt now says a question of its own, even one starting with "and", is its own.
- Suite3 web 4: the writer, told to reply NOT_FOUND when the sources say nothing of the request, refused a fetched
  flights page, and nothing was saved. The clause is gone; a body only of what the notes lack is still found by code.
- Fresh 8, batch 20c: once a done change could be gone on with, "ponlo también en la nota del launch" put the task
  in 1-1 Ana again. A card that goes on with a request already done leaves out the steps the person already made
  (`DoneAgain`).

**Batch 20e (few-lines overview):** fresh 19 now held the launch date, Lisbon in April, the 24-book goal, week 44 and
the kitchen on hold, but said 41 notes: the map counted the vault's PDF as a note (held-out 12 failed on it too). The
map counts notes apart from other files. Fresh 25 told the Properties note against its own properties as a clash:
a disagreement is between two notes, never a note with its own properties.

**Batch 20f:** fresh 24/26 (f19 and f25 pass), suite 59/66: held-out 12's "ok save that" under the longer overview
was written again from Home with write_note and cut off halfway. write_note for a text the task gives after a blank
line (an answer kept, a text pasted) is told to keep it with create_note (`ChangeMisuse.givenRewritten`).

**Batch 20h:** suite 59/66, fresh 24/26; h12's note is now kept whole, but the overview said "40 notes and 1 file"
beside three files in Assets (not every file is indexed) and labelled meetings' dates "Due". The overview's map holds
only notes and charts, and the prompt says a date alone is when it was, never due.

**Batch 20i:** suite 59/66 (h12 passes: 40 notes, no "Due"), fresh 23/26: fresh 25 made up a disagreement between
Kitchen renovation and Vendor call, which agree; suite3 33 left Design review out of a layout (varies run to run).
Disagreements are no longer the 12B's to find: the app tells a task that only links a note and is checked unlike that
note's one checkbox property (Reading list against `finished:`), and the prompt asks for what the app found alone.

**Batch 20j:** suite 58/66, fresh 24/26 (f25 passes: no made-up disagreement; s33 passes). Held-out 12 named the
meetings' `date` as "due" again: the prompt's own "its due date, status or goal" led it. A note's fact is now a
property by the property's own name as the map gives it.

**Batch 20k** (a new day: every reply drawn afresh): suite 56/66, fresh 22/26. Held-out 11 was told the Vendor call
met the request, unread, and answered again without it: a marked note still unnamed is named once more, to read
first when unread (`ConditionMembers.leftAgainOf`). Held-out 2's "ok ponle un total a la tabla" went on with two
questions and was routed with them as one question: a change the newest message asks, routed alone, is the turn's
work (`TurnRouter.changeAskedLast`, code deciding where the model routed the whole).

**Batch 20m:** suite 57/66, fresh 22/26; held-out 2 passes (the total row is added). Held-out 11: told twice to read
the Vendor call, the 12B answered without it twice; a marked note still unread is now read by the code and given
whole with the second telling (`ConditionMembers.givenOf`), counted as read.

**Batch 20n:** held-out 11 passes (the Vendor call given by the code; Kickoff's tasks and Stone & Co named), all else
as 20m: suite 58/66, fresh 23/26 by the 20m verdicts. Suite3 25 and fresh 20: the loop's conclusion named Stone & Co
and the Kickoff tasks, and the answer written from it dropped them. The answer's lost facts now count names too (a
word with a capital inside a sentence, written in the conclusion and the found text), asked for once.

**Batch 20o:** suite 57/66, fresh 22/26 (s25 and f20 now name Stone & Co; s28 added the trip's dates to two tasks).
The Kickoff's tasks, Ana's and Luis's, were left out of the loop's own conclusion: the summary skill gave figures and
dates, not what is to be done. It now gives the tasks a note gives, each with who does it.

**Batch 20p:** suite 58/66, fresh 23/26 (s25 and f20 pass: Kickoff's tasks and Stone & Co). Held-out 14 and fresh
22: asked how the folders could be laid out, the 12B sent Reading list "to Books", where it is, and every recipe to
Recipes, some twice. The code leaves out of an overview a line sending one note, in a few words, to the folder it is
already in, and a line said twice (`LayoutLines`).

**Batch 20q:** the layout filter fixed held-out 14 and fresh 22's moves in place, but left Reading list out of
held-out 12's overview ("Reading list: list of books" read as a move to Books). A note told after a colon is kept,
and a name inside a longer one ("2026-10-21" of "2026-10-21 Kickoff") is not one more note named.

**Batch 20r:** suite 58/66, fresh 23/26; held-out 12 back to whole. Fresh 22 still sent "Property notes" to Guides,
where Properties is: names are matched by each word's stem (its first six letters).

**Batch 20s:** fresh 22 then sent Vendor call "to the Meetings folder": "Meetings" named the template Meeting too, so
two notes were named and the line kept. The note named first is the one sent.

**Batch 20t:** fresh 22's layout is clean (every move real). Held-out 14 listed every note "to" its own folder until
cut off: the layout prompt asked "which notes go where"; it now asks only for the notes that would change folder.

**Batch 20u:** suite 59/66, fresh 24/26: held-out 14 and fresh 22 pass (a layout names only the notes that change
folder). Suite 40: asked whether the kitchen renovation is still on hold, the 12B said its status and left out the
callout it waits on ("> [!warning] Waiting / > Nothing starts before the vendor confirms the counters"). A note's
callouts read as prose: its title, a colon and its lines (`CalloutText`).

**Batch 20v:** suite 59/66, fresh 23/26: suite 40 passes (the callout read as prose), suite 25 and fresh 20 fail
(Notekea launch listed as a meeting; Kickoff's tasks left out). Fresh 20's conclusion gave both Kickoff tasks and
the answer written from it dropped them, unseen by the lost-facts check: a task found that the conclusion tells, and
none of whose words the answer says, is lost too (`AnswerFacts`).

**Batch 20w:** totals unchanged (suite 59/66, fresh 23/26). Fresh 20 got Kickoff's tasks back, but written again
with Notekea launch's two tasks named without their note, the 12B put them under Retro October. A lost task is
named with the note it is in.

**Batch 20x:** fresh 20 still put Notekea launch's tasks under Retro October, now named with their note: the answer
told of no Notekea launch, the conclusion's task list did. A task is lost only from a note the answer tells of.

**Batch 20y:** no change: the answer's "[[Notekea launch]] tracks it" (Kickoff's own line) counted as telling of
Notekea launch. A note only linked is not told of.

**Batch 20z:** suite 59/66, fresh 24/26 (fresh 20 passes: Kickoff's tasks and no others). Suite 25: asked for
every meeting note, the 12B gave Notekea launch an item, read only because Kickoff links it, and the conclusion
told nothing of it. An answer's item of a note read for a link alone, which the conclusion skips, is left out
(`AnswerItems`).

**Batch 21a:** no change: Notekea launch was read because the model followed Kickoff's link, not as a related note
the read named. An item of any note read that the conclusion tells nothing of (every word of its name past its
digits) is left out.

**Batches 21a and 21b:** the answer-items filter did nothing for suite 25 (its conclusion itself told of Notekea
launch and the template), and 21a's first form dropped suite 40's Budget 2026 row. Reverted: the fault is the
loop's choice of notes, not the answer's.

Suite 6: the arepas chart's first attempt ("Cooked? -> Done: Yes / Cooked? -> No: Cook more"), replaced in its own
turn, was read back in the next turn's record of what it looked up, and drawn again when a step was added. The
record lists only lookups; a change is the proposal's.

**Batch 21c:** suite 61/66, fresh 24/26, pools 384/391: point 1 met (held-out 20 and suite 6 pass). The review of
the round found no high finding; fixed from it: the layout filter leaves root notes alone, drops a line only when
it names one note, and takes a note named like a folder ("Meeting", "Daily") as the folder; names and tasks are
checked as lost only when the answer is in its conclusion's language; a section read gives callouts as prose too.

**Batch 21d** (on the Mac, with the review's fixes): suite 60/66, fresh 24/26, no unasked change and no text lost.
Held-out 19 ("borra todo el diario") asked which notes instead of offering the six: on the Mac the frame's "one or
several" was asked and answered "one", which the Linux batches 20z to 21c did not; nothing was trashed. Held-out 14, suite 32 and
fresh 22 moved Daily and Meeting to Templates, where they are: the review's fix took any note named like a folder
for the folder. The folders a line writes whole are now set aside before its notes are named ("Meetings" is the
folder, "Meeting" the note), and the filter is built once per answer.

Why held-out 19 differs: on the Mac the search found notes for the request and on Linux none, so only there was the
frame asked. Likely the reranker's gate (-8), with the best score close to it on either GPU; the score was not
measured. The frame counts "todo el diario" as one, as it is one thing: asking is fair, but its
seventh answer, all of them, was cut with the fifth and sixth.

**Batch 21e** (the layout fix): only held-out 14, suite 32 and fresh 22 change, each without the two moves in place.

**Batch 21f:** a question with more answers than the four shown was held back once, to be written shorter. Suite 39,
one of seven meetings, then offered "All of the above": taken out. The buttons wrap, so a question now shows eight
answers (`AskUserTool`, `WorkToolsTest`), with no more calls: the 12B wrote seven at most in the pools' 452 questions.

**Batch 21i** (Linux, the last commit of 21h): word for word 21c but suite 39 and fresh 19. Judged again, fresh 19
("resúmeme todo el vault en pocas líneas") failed, so fresh fell to 23/26: a list of titles with a property each,
"Notekea launch (status: active)" and never when it is due. An earlier judge had passed the same text.

**Why, and the fix:** one prompt told a summary, what matters most, what to mend and a layout, so each word changed
for fresh 19 changed the layouts (suite 33 laid out the whole vault again). Each has its own prompt now
(`OverviewKind`), and the model is asked first which it is, or which two (`VaultAskReader`, one short call more, only
for these). A layout of one folder is given that folder's notes alone: the code finds the folders the message may
name, the model says which it means, as "give me ideas to organize my folders" names no folder Ideas. When a note is
due goes before its other properties. `LayoutLines` runs on layouts only, so a place told after a colon counts too
("Reading list: Move to Books"), and a note leaving its folder ("from Books to Personal") is kept.

**Batch 21k** (both, with the review's fixes): suite 60/66 (90.9 %), fresh 24/26 (92.3 %), the eight graded
conversations that changed from 21c judged again and the rest the same. Suite 32 now fails, borderline: "Budget: Move
to Projects" names Budget 2026, already there, by half its name, which `LayoutLines` does not read.

**Open, the router:** "how should i organize my Recipes folder?" and "cómo organizarías mejor la carpeta de
Projects?" are answered as help with the app, how to make a folder.

## 2026-12-15, the second fresh batch and the open practice (batches 22a to 22e)

The second fresh batch (`fresh-2026-12-14`, 26 of chat and 6 of web, never read) scored 24 of 32 on #267, its web 2 of 6,
and the first batch's web had flaws in 4 of 6. A fresh batch is 32 conversations, chat and web: 29 pass it. So as not to
tune on it, a new open set was written (`practice-2026-12-15`, 26, and `practice-web-2026-12-15`, 14): 29 of 40 on #267.

| Request | What happened | Fix |
|---|---|---|
| "dale", "sí búscalo" under the web's offer | The notes searched again | The offer taken is the request its button makes (`WebAsked.offerOf`) |
| "guárdalo" under an answer from the web | No page to write from, or the memory tried four times | A typed save keeps it with its links (`SavedAnswer`); never a memory line (`MemoryTool`) |
| "si guárdalo" under a train's price | Put in Trip to Lisbon, which only the answer named | Only where the person's own words point (`PointedNote.keptElsewhere`) |
| "add them to my reading list", books of the web | A new note for each book beside the lines | None once the note named has its lines, unless the person's words ask for a note (`NewNoteOfTarget`) |
| "what's still open for the lisbon trip?" (suite 28) | Its two tasks, the note as a third, and the vault's 18 listed | That note's tasks alone (`TurnSources.tablesOf`); a name the question says is not lost (`AnswerFacts`) |
| A note of companion plants with its sources (held-out web 5) | A table with no source, the sites bare | The pages that back a table linked under it (`PageCited.tablesOf`); a site named links its page (`SiteLinks`) |
| The same | Three books appended, then one in their place | A shorter list is held once (`AppendedAgain`); a change put back goes back in (`MadeCalls`) |
| "márcalo tmb en la lista" after a card | The new card lost the rating of the one it replaced | Told once of what it lacks (`WaitingChanges`) |
| "cuánta agua llevan? y cambia el reposo" | The card, and no answer | `propose` has an answer where the message asks one (`ProposeTool.isAskedIn`) |
| "before march 1", said in December | Due nine months ago | A new task's day half a year past is next year's (`UnaskedDue`) |
| "Las notas y páginas no contienen…" | No web offered | Read as a lack (`AnswerPrompt`) |
| A mind map of the recipes (suite 14) | A chain of steps named "-> Arepas", in every batch; judges read the text, not the chart | An arrow with nothing before it leaves the step above (`ChartScript`) |

**Batch 22a, and what not to do:** 55 of 66, five below main. One line in the context of every turn ("Write what you tell
the person in Spanish."), a reworded tool and a reworded writer's prompt changed 45 of 98 conversations: the total row, the
money spent on trips and the saved train were lost. With the prompts as on main, and the extra words given only where the
code knows they apply, 8 of 98 changed. A word in a prompt every turn reads is measured on the whole suite before it stays.

**The pool, seed 11, at 383 against main's 384:** one task lost in three batches running, so a rule, not chance. The app
worked out 210 * 5 = 1050, and `LineFigures`, which backs a figure with two others of one line, took 1050 less 210 for a
note's line: 840, the wrong total, was no longer held. It reads notes only now. Seen by listing the lost task's calls by
tool and figure, without its words: the pool is still unread.

**Batch 22i** (Linux, the last commit, asked afresh on 2026-12-16 as the date is in the prompts): suite 60/66 (90.9 %), the
pool 384/435 and 391/439, the same as main. Failing: suite 2 (the Marta note lost its template and took Kickoff's tasks),
9 (Retro October told as having no decision), 25 (Stone & Co left out), 26 (Atomic Habits by its title alone), held-out 20
(a decision of another meeting added beside the agenda item) and held-out web 5 (one point with no link).

**The first fresh batch and the practice on 22i:** 27 of 32 (22 and 5), and 36 of 40 (22 and 14). Fresh 13 and 14 failed
on their cards being kept in the notes studied, which the judges before took as the app's way; with them, 29. Also
failing: fresh 2 and 20 (a meeting or a detail left out), fresh web 2 (a trip in April told as the best time), practice 1
(3,000 left, where `calculate` gave 6290), 18 (a chart file, not a pie in the note), 22 (a question beside a task, not
answered) and 26 ("a que soy alergico?" not found, though the memory holds it).

## 2026-12-16, nothing unasked and the answers (batches 23a to 24c)

After #268 the second fresh batch scored 26 of 32, still unread: only its general causes were asked of the judge. A new
open set was written from them (`practice-2026-12-16`, 12, and `practice-web-2026-12-16`, 4), what each must do before
any of it ran.

| Request | What happened | Fix |
|---|---|---|
| A note for a call with Marta, from the Meeting template (suite 2, held-out 20) | The template, read, said "Read them too" of the other meetings, whose tasks went into the note | A note of headings and empty bullets points to no other (`TopicNotes`); a note the proposal makes from a template stays so (`TemplateNote`) |
| "cuánto me queda?" with 6290 worked out (practice 1) | 3,000 said, held once, said again | Held twice, with what the tools gave beside it, and written from that when it is still made up (`AnswerFigures`) |
| "q se decidio en el kickoff? y agrega una tarea" | No answer on the card | A question word without its accent asks at a sentence's start (`ProposeTool`) |
| "a que soy alergico?" | Not found, though the memory holds it | The probe did not read the vault again after a memory kept with no card; the memory is headed as true as the notes |
| "rename the vendor call note…" | Title `Meetings/Stone and Co call`, refused at Do it | The note's own folder is left out of the title (`NewNoteTitle`) |
| "mejor época para visitar sintra?" (fresh web 2) | A trip in April told as the best time | An answer that says the notes lack it stands when the frame says no note is meant and no page was read (`TurnEnd`) |
| "el huerto mejor lo dejo para otoño" | One sentence changed, the line's other one lost | A sentence is changed in its place; any other piece is told once, with the whole line (`LineEdit.inPlaceOf`) |
| "take deep work off my reading list" | Refused four times, nothing done | `change_line` with an empty text takes the line out (`REMOVE_LINE`), only the very line the card shows |
| "I finished reading Sapiens, mark it" | `read: true` beside `finished: false` | A property is written only as a word of its own ("reading" wrote "read"), and the note's own are told (`UnwrittenWords`) |
| "how much water do basil plants need?" | "The notes do not specify…", no web offered | A lack with any verb, unless a colon says what they hold (`AnswerPrompt`) |

**What not to do:** asking the model whether the found text states the draft was wrong as often as the draft: it still
approved the trip in April and broke held-out 2. Taken out. A model asked about its own answer decides nothing.

**The review** (an agent with no context, 11 findings, before any of it left this branch): two could damage a note. Taking
a line out used the search by likeness, so with "Milk" gone Do it deleted "Milk chocolate"; and a changed piece kept both
its old and new time ("12:00 13:00 Lunch"). Left: a question with no accent after a comma ("oye, que se decidió…?"), one
wrong figure that drops a second sum beside it, and "what tags do I have?" if the frame says no note is meant.

**Batch 24c** (Linux, Compact, `1c9253d64`): suite 62/66 (93.9 %; its conversations word for word those judged in 23c),
pool 384/435 and 392/439 (main 384 and 391). Failing: suite 9, 25, 26 and held-out web 5. Open practice of the 16th: 12 of 16
(9 and 3); failing: the garden's harvest line changed and not its `season`, two answers longer than asked, and a cooking
time added with no link. **The second fresh batch: 27 of 32** (23 and 4; 29 pass it), no text lost, nothing unasked
proposed. Its causes, as the judge may tell them: answered from another field than the one asked about, a list in place
of the change, a reply too long, no web offered under a lack, and a look-up asked for that only searched the notes.

## 2026-12-16 and 17, a request read once and no lists of words (runs rules7 to rules18)

The developer's rule: a list of words that guesses what a request asks "is a patch and works in one language". All of them
are gone from the chat. The model reads the request once (`RequestReader`, `Asked`: the words that ask for the web, the
changes asked, how short, where and when), copying the person's own words; a rule that needs one thing more asks a small
question of its own (`WordsQuestions`, read by `ModelWordsReader`). Words that are not the request's own are dropped; a
question that could not be read holds nothing back. Rules are told by one engine, which fails its tests when two work
against each other (`TurnRules`, `RuleClash`). A classifier trained for it was tried, was not reliable and was deleted.

| Request | What happened | Fix |
|---|---|---|
| "añade la tarea: buscar en internet vuelos a Roma" (practice 9 of the 18th; the second batch) | The task added, then a tag no one asked for | Once the proposal holds what is asked, a change of another kind is refused each time (`AskedOtherwise.besideOf`) |
| A change asked for (the second batch) | Only a text in answer, its tools never called | Told once to make it or say why it cannot (`NeedlessEnd.answeredOf`) |
| "and tag it travel" after a card already done | The card's own changes asked again | An earlier message's changes go on only while its card waits (`ToolContext.waiting`) |
| "creala como nota en Meetings" (suite 9) | The Meeting template, empty, in place of the answer to keep | A note whose text the request gives is never made from a template (`AsWritten`) |
| "a note pulling together everything about focus time vs meetings" (fresh 2) | "Meetings are necessary for coordination", in no note | The writer was asked for 240 words of notes holding 150: never more than they hold, 60 at least (`WritePrompt.askedFor`) |
| "add them to my reading list" (fresh web 6) | Four of the five books named; plain bullets under boxes; a note of one of them | What the last answer named and the text lacks is told once (`AnswerItemsLost`); bullets take the list's open box (`ListedLine`); no new note once the note meant has its lines (`NewNoteOfTarget`) |
| "cuánto cuesta el metro de encimera de cuarzo?", then the web (fresh web 5) | Asked for the country, never searched | What a thing costs is no search of where to buy it (`WordsQuestions.BUYING`) |
| "ponle un total a la tabla" (held-out 2) | A new note in place of the table's row | With no note meant, text asked goes in the one note it is written from (`NewNoteOfTarget.changedOf`) |
| "actually add it to my garden plan instead" (suite3 web 5) | Three tips copied from a page, with no link; told a tip was lost when it was there | With no link left, each line cites the page read that backs it (`AnswerCited`); a line with every word of an item says it (`AnswerItemsLost`) |
| "agenda: go over the inspector panel" after a meeting note from the template (held-out 20) | The line appended with no heading, at the note's end under Decisions | Text whose words name one heading of the note goes under it, the heading read from the note in any language (`SectionNamed`, `AppendTool`); append's description says text for a section starts with its heading |
| "de que hablamos en las reuniones de octubre? resumen rapido" (held-out 11) | search "octubre" four times, shown the same four passages each time; the summary left out the fifth meeting (Vendor call) | A search the turn already ran shows the passages it has not shown yet, the next best, asked of the reranker beyond the first four; every one shown before, they are shown again (`SearchTool`, `PassageSearch.excerpts` count) |
| Café con leche: its ingredients added and the note made a recipe (held-out 16) | One card appended the ingredients, then wrote the note again; Do it wrote nothing, `NoteChanged`, the card's own append taken for an edit of the person's | A whole rewrite is written from the note as the card's earlier appends and rewrites of it leave it and takes their place on the card, its stale check still against the note on disk; the card's other changes of the note go after it (`FoldedSteps`, `WholeRewrites`) |
| "resúmeme todas las notas de reuniones" (suite3 25) | The meetings listed by their tag, the Meeting template with them, summed up as a seventh meeting | A tag's notes leave out the templates that carry it, for the notes made from them; the templates' folder still lists them (`ToolContext.tagged`, `ListTool`, `CountTool`) |
| "can u summarize all my book notes" (suite3 26) | The reading list, read, said to read the reading challenge too, and that one the budget; both summed up among the books | A task about every note a condition picks out is told of no note on the topic of one read: those it asks of are found by their folder or tag and marked one by one (`TopicNotes`, `ConditionMembers`) |
| "q decisiones se tomaron en las reuniones de octubre?" (suite3 9) | The answer named the Vendor call, unread; the loop read it and told the model to work its answer out again, and the 12B wrote it anew and dropped the Retro October it held | A note the loop reads for an answer asks to change only what it changes and keep the rest as written (`UnreadConclusion`) |
| "which note has the counters quote?" (fresh 9) | Vendor call named, with the kitchen note that links to it; never Stone & Co, the quartz or the six weeks, though the loop had read Vendor call | A note asked for is the fact asked: the answer gives with it what that note itself writes of the thing, not only a note that points to it (`FoundAnswerPrompt`) |
| "busca una receta fácil de pastéis de nata" (fresh web 3, every run of the 12B) | The Nestlé page's five first ingredients, "no steps on that page", and another page's first two steps; no baking | The page's start, its first 3 000 characters, was 58 % share-link addresses and ended inside its ingredients; its steps lay past it and lost the three further places to other pages' parts. The model reads a page's words: a link is given by its words, never its address, which is never followed, and the start is 3 000 characters of words (`PageWords`, `PagePassages.startOf`); the recipe's whole steps now fit in it |
| "what do i need to buy for monday's meals?" (fresh 7, mainmac and qual1) | The list left out "2½ cups of warm water" of Arepas | Not the code: every run read Arepas whole, the three lines in the read result, and took the same steps; the model's own answer left the water out (plain1, mainfresh and speed1 kept it from the same reads), a choice of what is bought. No fix |
| "how many meetings did I have in october?" (suite3 31, qual3) | Answered 5 right (Retro October and Vendor call, the latter unread); the loop read Vendor call and told the model to keep the rest of its answer, and the 12B wrote another, 1-1 Ana in and Retro October out, then said 5 and listed 6 | The prompt holds what was found, never the model's own calls: told to keep an answer it was not shown, it could not. The read before a conclusion gives back the call held, so the rest is kept from it (`UnreadConclusion`) |
| "q libros tengo y cuales me gustaron mas? hazme una tablita en una nota" (held-out 1, qual1 and qual3) | Took the books read, three, and left out Atomic Habits and Sapiens | Not the code: the first call, given the same notes, chose `find books with read true` over `find books with rating`; the only text it saw differ was the append tool's description, and speed1, on main with none of this branch, took the same steps and failed the same way, while mainmac, mainfresh and plain1 passed. No fix |
| Pool runs qual2, seeds 11 and 10 (arquitecta twice, housing-coop) | Lost against main. arquitecta: one ask task read other notes and paired a total with the wrong area; one writing task read two notes, not six, before writing; housing-coop: after a first search, the same date searched three times | Mostly not the code: the ask task's first change came after one search and four reads no commit of the branch changes; the writing ones after the append tool's description, in their prompt, changed. What was the code: a search hid every passage any earlier search had shown, so a search in other words, another question, was shown only lesser passages. Only the same words run again show the next (`ToolContext.searched`, `SearchTool`) |

**What not to do:** asking "does it ask for a new note?" alone read "add them to my reading **list**" as a list to be
made, and another example did not change it: words that name the note there is ask for none, by the code.

**A measurement took the PC down** (2026-12-16, 16:58): the pool used a Gradle daemon the Claude app had started, and the
system, out of memory, closed both. Measurements run in their own service with a memory limit and no shared daemon.

**Run rules17** (Linux, Compact, `c9e6423cf`): suite 61/66 (92.4 %), the pool 386/435 and 392/439 (main 384 and 391).
**Both fresh batches pass:** the first 31 of 32 (25 and 6), the second, still unread, 29 of 32 (23 and 6); 29 pass a batch.
Nothing unasked proposed and nothing lost in any of them. A judge with no context read both batches on rules16, whose
conversations are word for word those of rules17; the suite is the one read on rules11, with every case that changed
since. Failing: suite 6, 9 and 25, held-out 11 (a short summary leaves out Vendor call), held-out web 5, and fresh 2
(Retro October never read). The second batch's causes, as the judge may tell them: a change asked for answered as not
found, figures that disagree told without saying which meet the question, and a reply longer than asked.

**The review** (an agent with no context, 8 findings, before any of it left this branch): what an earlier message asked
and was never done was refused each time (`Asked.earlier`, dropped once its card is done); a change refused beside part of
what is asked called the proposal whole; a change its reading left out had no way in, so its words are asked first
(`ChangeQuestions`); any second line dropped the template asked for; "Ana" was found in "mañana"; a summary could replace
an answer and lose one of its notes; a remark under a reading list became a task. **Run rules18** (`52e97461c`) has the same
conversations as rules17, word for word, and the same pools. `1.14-02` of the Auto-Test failed once and passed when run
again, with nothing of its own changed: its cause is not known.
