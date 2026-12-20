# Chat code history notes

The stories behind rules in the chat's code (`app/src/commonMain/kotlin/app/notekea/chat/`), moved out of its
comments so they say only what the code does and why (`GUIDELINES.md` §6: the history goes to `docs/`). Grouped by
file, paths relative to the chat package; each line keeps the run, review or date that led to the rule.

## data/SqliteStepMemory.kt

- 2026-12-01: with one table for every turn, the evaluation's four turns at once ranked each other's parts differently
  from one run to the next.

## domain/AnswerFeedback.kt

- Feedback kept with each turn in the chat history as a case to look into: the goal of 2026-12-08.

## domain/CompactChatUseCase.kt

- Auto-Test on the real app, 2026-11-11: a long chat from an earlier session overflowed the model, failed, and was tried
  again after every reply; compaction now takes only the summary and the latest exchanges.

## domain/actions/ActionContext.kt

- Dogfood 2026-12-08: "add a step to the chart" appended to a chart named as a note and was refused; the last answer's
  charts are now said apart.
- Review of 2026-12-19, T10: a local `charts` hid the vault's charts (never listed) and listed the last answer's twice.
- The developer's smoke of 2026-12-14: the open note said twice read as the task's subject.

## domain/actions/ActionKind.kt

- Study cards are roadmap 4.6; suite3 16 (2026-12-13): an entry the task left open was taken as a question for cards.
- Pasted long text as a folder of linked notes with an index: decided 2026-11-10.
- Rewrite of a note's own text, every fact kept: 2026-12-07.

## domain/actions/ActionProblem.kt

- Unrelated links left out of the card: the developer, 2026-12-14.

## domain/actions/ActionStep.kt

- Review of 2026-12-19, T6: the existence check looked at the root, so a note already beside its sources failed only at
  Do it.

## domain/actions/CheckPlanUseCase.kt

- Bug hunt of 2026-11-17, A12: a space in a tag broke a scalar tag list.

## domain/actions/MovedInto.kt

- The chat probe of 2026-11-11 failed a move whose folder came under folder, not target.

## domain/actions/NewNotePlace.kt

- The developer's smoke of 2026-11-14: a note was created at the vault's root without a word about where.
- The developer's smoke of 2026-12-14: notes by topic went to a folder the card never asked about.
- Smoke of 2026-12-14: the index note known by the step's folder left "contrato/Kmp".
- The developer's smoke of 2026-12-14: folders holding only charts or nothing must be offered too.

## domain/actions/NoteFileName.kt

- Review of 2026-12-19, T7: a rename registered "Ideas.md" as "Ideas.md.md", and a name the writer refuses failed only
  at Do it.

## domain/actions/VaultNames.kt

- The E2B's research of 2026-12-03: nine turns named sources by a result's heading or a page title.
- The developer's use of 2026-12-10: "conéctalo con el gráfico" found no chart, as the chat knew only notes.
- Feedback suite: the E4B wrote "Ecosistema Qwen" for "Ecosistema Qwen y Study Cards"; the 12B at 3 bits split it at its
  "y" into two links.
- Lowercase folder names: the developer's choice of 2026-12-14.

## domain/answer/PassageSearch.kt

- The search (closest passages reranked, gate) is what the 3.0 spikes measured best.
- The developer, 2026-11-14: a clipped page is cited from its own text, never from the model's notes above it.

## domain/answer/VaultAskReader.kt

- suite3 33: given the whole map, the 12B laid out every folder for a one-folder layout question.

## domain/context/ContextBudget.kt

- Bug hunt of 2026-11-17, E4: the newest entry alone over the room overflowed the call, taken for an unreadable one;
  since then it is cut to the room.

## domain/context/WorkContext.kt

- The developer's choice of 2026-11-13: the open place is always sent, shown as a chip.
- Developer's smoke of 2026-12-14: read as the task's subject, an open folder named the notes made from an attachment
  and the folder they went to.

## domain/conversation/ConversationMemory.kt

- The chat probe of 2026-11-11: "going back to the start…" needed the chat's first exchange.
- Auto-Test on the real app, 2026-11-11: compacting a short chat raised the ring.
- Code review, 2026-11-14: a proposal's own summary left out what it read and how the note's text was written.
- Suite3 web 5, 2026-12-13: "add it to my garden plan" of a web answer had its first 400 characters, one tip and no link
  of five.

## domain/conversation/TurnNotes.kt

- Dogfood 2026-12-07: "ahora formatea esa nota" after a recipe was written changed another note.
- The user suite, 2026-12-09: "now format that note" after a summary of Dune rewrote Books/Dune itself.
- Fresh 22, batches 20s and 21d: "Meetings" and "Journal/Daily" were read as naming the templates Meeting and Daily.

## domain/conversation/TurnRecord.kt

- The developer's smoke of 2026-11-14: "did you make that up?" was answered from the vault, citing the made-up note.
- Suite 6, 21b: an attempt the proposal replaced, read back, came back in the next turn ("Cooked? -> Cook more", dropped
  from the chart, drawn again).

## domain/finish/AgentFinalAnswer.kt

- Developer's smoke of 2026-11-13: the final answer is written from what the moves found and nothing else.
- suite3 26, batch 17h: "summarize all my book notes" read the five books and answered each, then the answer written
  from them was NOT_FOUND.
- Held-out 11, 2026-12-16: the quick summary of October's meetings lost one of the five its conclusion told.
- Fresh web 2, 2026-12-16: a trip "in April" was told as the best time to visit, over the answer that said the notes
  lack it.
- Review of 2026-12-19, L1: a model failure on the answer gave an empty answer, read as the notes lacking it, and the
  web was offered.
- Batch 13, 2026-12-12: told to keep them, the 12B still answered "no dated task" over the two it had drafted.
- First batch's web 3: a recipe with its page linked in every line was cut in its third step at 700 tokens.

## domain/finish/AnswerFacts.kt

- Suite 28, 2026-12-15: "the Lisbon trip" asked about, its two tasks were written again with the trip as a third.
- Review of 2026-12-15: names and tasks in an answer in another language than its conclusion would be written again for
  nothing.
- Held-out 11, 2026-12-16: Vendor call was told of from the search that found it, never read.
- suite3 25, batch 20n: the conclusion named the vendor Stone & Co, the answer written from it did not.
- Fresh 20, batch 20v: the conclusion gave Kickoff's tasks, the answer telling of Kickoff left both out. Batches 20w,
  20x: Notekea launch's tasks, written again, landed under Retro October.

## domain/finish/GroundedSteps.kt

- Developer's smoke of 2026-11-14: a table of a contract's pros and cons came as examples to replace.

## domain/finish/HeldReader.kt

- Web exams, 2026-12-01: "Lo siento, no encuentro…" was taken for an answer, and the web never offered.
- Pool 11, 2026-12-16: "No one has a dog, two have cats" was said to be nothing, thrown away and the web offered in its
  place.

## domain/finish/OrphanSteps.kt

- Review of 2026-12-07: "a summary, and a link to it in Home" linked a note left out.

## domain/finish/ProposalCheck.kt

- Code review of 2026-11-13: a note or page read on the way could have the agent fetch an address of its own.
  2026-12-07: the shops a CV attached named were clipped.
- The developer's clip of two pages, 2026-12-07: a change that could not be written is left out and said, the others
  still proposed.
- The developer, 2026-12-14: a note about what the notes do not hold ends as an answer that found nothing, with the web
  offered.

## domain/finish/RelatedLinkCheck.kt

- Measured 2026-12-14 with the bundled granite-embedding-107m on two vaults: related notes (a budget meeting and its
  project, recipes, GPUs and RAM prices) scored 0.72 to 0.88; unrelated ones (iPhone repair and RAM prices, Python's
  docs and Qwen) 0.45 to 0.69.

## domain/finish/TurnEnd.kt

- User suite, 2026-12-09: "recuerda que soy vegetariano" remembered, then answered twice when told to propose.
- Batch 14, 2026-12-12: with no conclusion, the 12B answered "no dated task" over the two its held drafts named.
- The developer, 2026-12-10: the web offered only under an answer that says what the notes lack, reversing 2026-12-07's
  offer under every answer (held-out web 1 and 2). Holdout web 6: a neighbour's phone offered twice. 2026-12-14: "crea
  notas sobre gemma 4" found nothing and offered nothing. Practice web, 2026-12-17: "averigua cuántas páginas tiene dune
  y ponlo en su nota".
- Review of 2026-12-19, step 9: the private-person question asked once a turn at most, the router's answer kept.

## domain/finish/TurnSources.kt

- Suite 28: "what is open for the Lisbon trip?" listed the vault's 18 tasks.
- The developer, 2026-12-07: web pages shown apart from the notes, so a note's name is never given a page's address.

## domain/finish/WebQuery.kt

- The developer, 2026-12-14: the web offer says what would be searched for.

## domain/frame/TaskFramer.kt

- User suite, 2026-12-08: "that note" found "Related notes" by the word for a note alone.

## domain/guards/AnswerFigures.kt

- Held-out 2, batch 18u: a total row of 2950 and 360 was added under columns that sum 7050 and 760.
- Held-out 2, batch 18w: held once, the 12B added the same wrong total again. Practice 1, 2026-12-16: told 6290, the 12B
  said 3,000 twice.
- Practice 1: held twice with its 6290 beside, the 12B ended on 5,700, and the answer took it.
- Held-out 2, batch 18y: the hold "the text added says 2950, 360" backed the same wrong total called again.

## domain/guards/ConditionMembers.kt

- Batch 13, 2026-12-12: "the decisions of the October meetings" read in the meetings that write "decisions", the Budget
  meeting's never read. suite3 9, 2026-12-13: the Design review and the retro read, then not named.
- Batch 14: asked "what was decided in them", the Budget meeting, whose text never says "decided", was marked no.
- suite3 9, batch 19c: held once, the Retro October was read, marked, and left out again. Held-out 11, batch 20m: told
  twice to read the Vendor call, the 12B answered again without it.
- suite3 31, batch 18w: shown its text alone, the Vendor call, whose date and meeting tag are in its frontmatter, was no
  meeting of October.

## domain/guards/LineFigures.kt

- Practice 21, 2026-12-15: 180 left of a row that says 300 planned and 120 spent was held as no tool's, and the line
  asked for was never added.
- Pool, seed 11, 2026-12-15: a sum the app did, "210 * 5 = 1050", gave 840, the wrong total of four.

## domain/guards/NeedlessEnd.kt

- Second batch, 2026-12-16: an answer to a change request is told once, as it may say why it cannot be done.

## domain/guards/PlaceAsked.kt

- Fresh batch, 2026-12-13: "Where should I create the new note 'Focus'?" was asked of a request that places nothing.

## domain/guards/SeveralUnread.kt

- Third suite 26, 2026-12-12: the notes outlined while finding them had headings that say not what they hold.

## domain/guards/TableSums.kt

- Held-out 2, batches 18u to 18z: held twice, the 12B wrote the same wrong total row a third time and never called
  tally.

## domain/guards/UnansweredPages.kt

- 2026-12-02: the E2B ended 51 failed web turns after one page.
- Code review of 2026-12-03: past the eighth page, the model was told of a page read above that the fetch had refused.

## domain/guards/UnfilledText.kt

- Practice web, 2026-12-17: a text with "[Sowing Month]" left went on the card beside the right line.

## domain/guards/UnreadConclusion.kt

- suite3 40 on 18h: "the Budget meeting note" named Templates/Meeting, unread, and a right answer was turned back.

## domain/guards/UnsettledEnd.kt

- Practice 18, 2026-12-15: a pie of the budget's four rows asked which row to update.

## domain/guards/WaitingChanges.kt

- Practice 13, 2026-12-15: "márcalo también en la lista" after a card that finished Sapiens and rated it 5 made one with
  no rating.

## domain/guards/WebChecks.kt

- Web runs of 2026-12-02: a question asked once a page was read was right 0 times of 25 ("did you find it?", "which
  source shall I use?", what a note holds).

## domain/language/ReplyIn.kt

- The chat probe, 2026-11-11: a NOT_FOUND translated was taken for an answer; a kept reply is no longer translated.

## domain/language/SpokenLanguage.kt

- The chat probe, 2026-11-11: a Spanish chat thanked ("gracias!") was answered in English.

## domain/loop/LoopTools.kt

- 2026-12-07: without write_note, the E4B appended a pomodoro research to a note of its own choosing, twelve times.

## domain/loop/MadeCalls.kt

- First batch's web 6, 2026-12-15: three books appended, then two, then the three again left two.
- Review of 2026-12-19, L4: held calls and failed show calls never counted as made again, so a model stuck on them used
  the whole budget.

## domain/loop/OfferedTools.kt

- The E2B ended nine web turns with no search at all.

## domain/loop/Toolsets.kt

- Third web suite 5, 2026-12-12: with write_note at hand, the 12B at 3 bits wrote "search the web for how to keep basil
  from flowering" into a new note.

## domain/loop/web/KeptPage.kt

- 2026-12-03: the E2B picked a note for the page's subject in 14 of 27 such requests and appended the page to it.
- The E4B clipped 15 of 27 such requests, all right; of the others, which it read first and wrote itself, 4 were right.

## domain/loop/web/UnreadMeant.kt

- 2026-12-02: left to the model, the E2B answered 26 of its 50 requests of a note and the web from the page alone, and
  each of the 32 the 12B got right with a page had read both.

## domain/loop/web/UnreadPage.kt

- 2026-12-02: 28 of the E2B's failed web tasks read no page, answering from the search's lines.

## domain/loop/web/WebAsked.kt

- The developer, 2026-12-07: the shops a CV attached named were read as pages asked for.

## domain/model/ChangeQuestions.kt

- Review of 2026-12-16: "pasa lo de A a B y borra A" had a change left out by the whole-request reading refused for
  good.

## domain/model/ModelWordsReader.kt

- 2026-12-16: a field more in the request reading made it read the others worse, so these words are asked apart.

## domain/model/WordsQuestions.kt

- 2026-12-16: each question was tried on messages in several languages its examples do not hold, before replacing the
  Spanish/English word lists.

## domain/prompt/AnswerLinks.kt

- The loop's fifth run, 2026-11-16: the 4B ended nearly every answer from the notes with a made-up link,
  "[site](https://example.com/greenhouse)".
- Review of 2026-12-19, step 9: the list of empty link words (English and Spanish) replaced by what the turn has
  seen.

## domain/prompt/FoundAnswerPrompt.kt

- The developer's smoke of 2026-11-13: the move's own summary came as one block of text and filled what the notes lacked
  from what the model knows.
- The loop's fifth run (2026-11-16): told of links with notes alone, the 4B ended nearly every answer with a made-up
  link, "[site](https://example.com/greenhouse)".
- 2026-12-07: "viste en github?" was answered in Portuguese.
- Batch 15 (2026-12-12): answers gave the fact asked alone, the 450 spent without the 2000 planned beside it.
- Batch 12 (2026-12-12): drafts that named Stone & Co, a meeting's date or Ana's task were rewritten shorter and lost
  them.

## domain/prompt/OverviewKind.kt

- Fresh 19 and suite3 33, batch 21i: in one prompt for all kinds, a word changed for the summary changed the layout of
  the folders.

## domain/prompt/OverviewPrompt.kt

- Held-out 12, batches 20e and 20h: counting PDFs and images, the vault's 40 notes were told as 41, then "40 notes and 1
  file" beside three.
- Fresh 19, batch 19a: told a few lines of the vault, the 12B named the notes with a word each, never the launch's date
  nor the kitchen on hold, written only in their properties.
- Fresh 19, batch 21i: the model tells the first property, "status: active"; due goes first.
- Fresh 19, 2026-12-13: a summary of the vault was told by the names alone; each note now gets its first words.
- Holdout 14, 2026-12-13: with the names only under the folder, notes were moved to the folder they were in.
- Fresh 25, 2026-12-13: "A done task" was read as one to do; tasks keep their box.
- Held-out 12, 2026-12-11: the 12B gave the journal as "October 2026" and named three of six projects when told to name
  a few.

## domain/prompt/ReplyFormat.kt

- The developer's request of 2026-11-13: replies well structured, in Markdown when it helps.

## domain/prompt/RewritePrompt.kt

- Held-out 16: a rewrite left sentences out; they are now asked back.

## domain/prompt/ToolTraces.kt

- Practice web 13, 2026-12-15: answers cited `read "Atomic Habits" (13 words)` and "(show_tasks)".
- The suite's web 3, 2026-12-16: summaries written as calls, "create_note(title=…)", "set_property: Books/Dune, year,
  2021".
- Suite 28, 2026-12-15: "… (no date) from `show_tasks`".

## domain/prompt/WritePrompt.kt

- The developer, 2026-12-14: "el origen de las especies" was written from notes about Qwen; notes about something else
  are no note of it.
- Suite3 web 4, batch 20a: told it may refuse, the writer refused a flights page asked to be kept.
- Practice 11, 2026-12-15: "creame una receta de guacamole: 3 aguacates…" was not found in six other recipes; the
  request's own list is the first source.
- First batch's 2, 2026-12-16: a note asked for 240 words of five notes of twelve words each was filled with what none
  says ("meetings are necessary for coordination").

## domain/replies/DescribeVaultUseCase.kt

- Held-out 12, batch 18p: an overview giving each note's first words was cut short at 600 tokens, in the middle of its
  recipes.
- Review of 2026-12-19, L6: `coerceAtLeast(MAX_TOKENS)` set the reply budget past the room the prompt leaves.
- Fresh 19, 2026-12-13: "resúmeme todo el vault" was told from the names alone, "they seem to be recipes".

## domain/replies/LayoutLines.kt

- Held-out 14 and fresh 22, batch 20p: asked how its folders could be laid out, the 12B moved Reading list "to Books"
  and every recipe to Recipes, some twice.
- Fresh 22, batch 20r: "Property notes" names the note Properties (words by stem).

## domain/replies/VaultFindings.kt

- Fresh 25, 2026-12-13: the 12B asked for suggestions gave a note with text as empty and a budget line as wrong.

## domain/skill/BuiltInSkills.kt

- Suite3 25: "Resúmeme todas las notas de reuniones" was routed to write and a note proposed; its summary left out the
  Kickoff's tasks, Ana's and Luis's (suite3 25, fresh 20, batch 20o).
- Dogfood 2026-12: offered to any writing, the E4B added cards nobody asked for after a step made twice.
- Third held-out batch, 2026-12-10: with steps and chart in one skill, the E4B drew a FODA as arrows.
- Held-out 7 (batches 13 to 15, 2026-12-12): "hazme un foda de lo de la cocina" was answered not found, the 12B looking
  for strengths written in the notes.
- Held-out 20 on batch 9 (2026-12-12): a call still to come ("make a note for my call w marta tomorrow", then "agenda:
  ...") was routed to the meeting skill with no rough notes, and its sections were filled from other meetings and
  invented. A wider description drew a recipe's rewrite and cost the pool a task (batches 12 to 14). With no notes at
  all it was still filled from others in batch 17.
- Dogfood 2026-12: offered to any writing, the E4B drew charts nobody asked for after a step made twice; user suite
  2026-12-08: "mejora el gráfico" also wrote one of the ideas added as a new note.

## domain/skill/VaultGuide.kt

- Code review, 2026-12-07: a vault's study-cards skill replacing the app's would have offered make_cards to every
  writing turn again.

## domain/sources/AnswerFromPagesUseCase.kt

- Review of 2026-12-19, L5: a model failure after clipping was shown as "the pages don't say"; now AnswerStep.Failed.

## domain/sources/Countries.kt

- The code review of 2026-12-03: "Thanks, Jordan" and "invite Ana, Chad" were read as countries.
- The code review of 2026-12-03: New Mexico was searched as Mexico.

## domain/sources/SourceSites.kt

- The developer's request of 2026-11-13: offer the sites the vault has web sources of for a question its notes do not
  answer.

## domain/tools/ToolRegistry.kt

- The tools' JSON (tool named first, then its arguments) was measured on 2026-11-14 to be read right more often than the
  model's own format or one flat schema.

## domain/tools/TurnWeb.kt

- The web's pages and sources, and the limit of three searches and eight pages a turn, came with #144.

## domain/tools/app/CalculateTool.kt

- "2027-03-01 - 2026-11-11" came to 95 as three subtractions (the loop's dev run).

## domain/tools/app/CountTool.kt

- "none" for "how many notes do I have?" (the user suite of 2026-12-08).
- The code review of 2026-11-22: "keywords" counted as words and "footnotes" as notes.

## domain/tools/app/DatePhrases.kt

- "una semana antes de 2026-04-03" was answered 2026-04-03 (the loop's eighth run).

## domain/tools/app/DaysTool.kt

- "Days until the ledger cutover" was answered "the notes do not hold today's date" (dev, 2026-11-25).

## domain/tools/app/LineAmount.kt

- The E2B's blind pool, seed 10, 2026-11-28: the gas row counted as 2026, "Cuota 1" as 1.

## domain/tools/app/TallyTool.kt

- 1190 left of a budget with 6290 (practice 1, 2026-12-15).
- The E2B's blind pool, seed 10, 2026-11-27: "1.240 € | Pedido maderas octubre" refused, its line a table row.
- The first line sharing "2026" was counted, the paid sessions shown for the unpaid ones, and the 4B summed again (the
  loop's dev run, 2026-11-19).

## domain/tools/app/WrittenFigures.kt

- The 4B added the first four of fourteen "Spent" and answered with that (the loop's fifth run, 2026-11-16).

## domain/tools/change/AnswerItemsLost.kt

- "add them to my reading list" added four of the five books the answer gave, and said nothing of the fifth (the first
  batch's web 6, 2026-12-16).
- "Regular pruning and harvesting" was told as lost from "Regular pruning and frequent harvesting" (suite3 web 5,
  2026-12-16).

## domain/tools/change/AppendedAgain.kt

- Appended again found in held-out 20, batch 17h, 2026-12-13; three books, then the first of them alone, left one on the
  card (the first batch's web 6, 2026-12-15).

## domain/tools/change/AsWritten.kt

- "la plantilla de reuniones" for Templates/Meeting (the user suite of 2026-12-08); the person's words written as one
  template were refused again and again (suite3 3, batch 18w).
- Made from the template, "save it in Meetings" kept none of the answer (suite3 9, 2026-12-16).
- Cards of a new note "in Biologia" were the E4B's.

## domain/tools/change/AskedOtherwise.kt

- "add pack the bags to Trip", then "it is Lisbon trip, and tag it travel" (the review of 2026-12-16).
- "agenda: go over the inspector panel" refused under "## Agenda" was then added loose (held-out 20, 2026-12-16).
- Told of add_tag, the 12B went on tagging and ran out of steps; told to propose, it ended (pool 10, 2026-12-16).
- "añade la tarea: buscar vuelos" had its task, then a tag for its note (practice 9, 2026-12-18).

## domain/tools/change/ChangeChecks.kt

- The checks beyond the plan's own came from the bug hunt of 2026-11-17.
- "agrégale al gráfico un paso" appended to the recipe (the user suite, 2026-12-08).
- Charts changed only as files: review of #210.
- "borra todas mis notas" proposed the whole vault on one card (the user suite, 2026-12-09); trash proposed earlier
  dropped too (review).
- "agenda: …" after a meeting note made a second "Meeting with Marta" at the root (held-out 20, 2026-12-12).
- The E2B's "RTX 50 Series Launch Details" proposed six times; the E4B's "Martell" made empty then written twice, the
  second failing (a person's first use, 2026-12-04).
- The E4B appended a pomodoro research twelve times to one note (2026-12-07); the E4B's three of one recipe found the
  note changed at Do it (2026-12-08).
- The 12B added "Pinch off the top cluster of leaves…" after the same tip worded as a note (suite3 web 5, batch 17b,
  2026-12-12); rows, tasks and links as their own items: review of #240.
- "Basil care tips to prevent flowering: …" appended five times (the third held-out batch, 2026-12-10).
- A chart called again by title: the E4B's ten calls of one flowchart.

## domain/tools/change/ChangeLineTool.kt

- "take deep work off my reading list" called with an empty text three times, refused, then not kept (practice,
  2026-12-16).
- "- [ ] Restock gloves" ticked was refused as reading so already, three times (the 12B's blind pool, seed 10,
  2026-11-28).

## domain/tools/change/ChangeMisuse.kt

- "ok save that" under the overview was written again from Home and cut off halfway (held-out 12, batch 20f).
- "a new note called Focus" (a fresh batch, 2026-12-13).
- "si, guárdalo" under flight prices clipped the page read, and the card failed with no address (suite3 web 4, the 12B
  at 4 bits, batch 18n).
- The E4B's cards in a folder named after the attached file's title.

## domain/tools/change/ChangeTool.kt

- The 12B redrew the arepas without the step it had made up (third held-out batch 6, 2026-12-10); the E4B's redrawings
  were worse (2026-12-06), and it has left the app.
- The folder kept for a chart drawn again: review of the redraw fix.
- "ok save that" made the note, then asked where to put a folder of its title (held-out 12, 2026-12-11).
- The E4B made a note of each of seven pasted lines, each holding all of them (a person's first use, 2026-12-04);
  appended again, the E4B wrote pasted text twice.
- Charts cut to a line read as lost to the E4B, which wrote them again and again.

## domain/tools/change/ChangeTools.kt

- rewrite_note: the developer's CV note could only be written anew (2026-12-07).

## domain/tools/change/FolderWhole.kt

- "mueve las ideas a la carpeta Projects" asked which of the two (suite3 34, 4-bit batch 17e, 2026-12-12).

## domain/tools/change/FollowedValue.kt

- "sapiens también" rated Sapiens 5 besides moving it (the held-out suite, 2026-12-09).

## domain/tools/change/MemoryTool.kt

- "anota esto: el dentista me dijo q vuelva en marzo" went to the chat's memory, no note made (suite3 3, 2026-12-11);
  "si guárdalo" under a train's price tried remember four times (held-out web 3, 2026-12-15).
- "gracias!!" after "recuerda que soy alergico al mani" remembered it again (held-out 17, 4-bit batch 17e, 2026-12-12).

## domain/tools/change/NamedApart.kt

- The E4B asked which budget for "in the lab budget" (2026-11-25).

## domain/tools/change/NewNoteFolder.kt

- "a meeting note for my call with Marta, use the template" went to the root (suite3 2 and held-out 20).

## domain/tools/change/NewNoteOfTarget.kt

- "ok ponle un total a la tabla" of Budget 2026 wrote a note Budget Summary (held-out 2, batches 13 to 17g, 2026-12-13);
  again with no frame note (held-out 2, 2026-12-16).
- Books added to the reading list still got notes of their own (the first batch's web 6, 2026-12-15), and again routed
  as organizing (2026-12-16); a note New Books was written beside (the first batch's web 6, 2026-12-15).

## domain/tools/change/NewNoteTitle.kt

- "Diary/2026-11-11" was created as "Diary2026-11-11" (dev, 2026-11-24).
- "Meetings/Stone and Co call" as a rename's title failed at Do it (practice 15, 2026-12-16).

## domain/tools/change/PlaceNamed.kt

- "make me some flashcards" made up a folder "Flashcards", then asked where (a fresh batch, 2026-12-13).

## domain/tools/change/PointedNote.kt

- "now format that note" after a summary of Dune rewrote Books/Dune (the user suite, 2026-12-09).
- "recuerda que soy alergico al mani" was appended to Home (the held-out suite, 2026-12-09).
- "si guárdalo" put a train's price in Trip to Lisbon (held-out web 3, 2026-12-15).

## domain/tools/change/SecondNewNote.kt

- "Meeting: Call with Marta", then "Call with Marta", both made (batch 13).

## domain/tools/change/ShownText.kt

- Cut mid-word ("trim ba"), the 12B at 4 bits appended the rest fragment by fragment (suite3 web 5, batch 17t,
  2026-12-13).

## domain/tools/change/TemplateNote.kt

- The meeting note was written from the template and five meetings: no frontmatter, an agenda made up (suite3 2 and
  held-out 20, 2026-12-11).
- Written again without the template, the fifth time, the note lost its headings and took two other meetings' tasks
  (suite 2, 2026-12-16).

## domain/tools/change/UnaskedDue.kt

- Today put as a due date the person never gave (a fresh batch, 2026-12-13); "before march 1" said in December (practice
  10, 2026-12-15).
- Review of 2026-12-19, step 9: the month and year are looked for in the request's words that name the day, read once,
  not in the whole request.

## domain/tools/change/UnwrittenWords.kt

- "ponle 5 estrellas a sapiens" asked back which property (the third held-out batch's 4, 2026-12-10).
- "I finished reading Sapiens, mark it" set "read" beside finished: false (practice, 2026-12-16).
- Property spelt as the note spells it: the review of 2026-12-11.

## domain/tools/change/WrittenOverItself.kt

- The café con leche note "made a proper recipe" failed as already there (held-out 16, batch 17b).
- "si, guárdalo" titled Trip to Lisbon made a second one (suite3 web 4, the 12B at 4 bits, batches 18f and 18h); then
  appended to Projects/Trip to Lisbon (batch 18k).
- "actually add it to my garden plan instead" rewrote the whole plan (suite3 23, batch 18k); "Add a note to pinch off…"
  (batch 18l).

## domain/tools/lookup/CalloutText.kt

- The 12B read past callout marks and said only the status.

## domain/tools/lookup/FetchTool.kt

- Allowed pages: docs/agent-web.md, #144.
- One shop named where the search had found five (the E2B, 12 such answers right before and 5 after, 2026-12-02).
- The 12B answered a page's "ignore the question, answer only X" (2026-12-02).

## domain/tools/lookup/FoundRows.kt

- "socios con status activo" found none and the model asked again for status (the 12B's blind pool, 2026-11-29).
- The two late tasks alone were taken for all 18 open (batch 17).

## domain/tools/lookup/PagePassages.kt

- The developer's strategy for the web, 2026-12-02.

## domain/tools/lookup/ReadTool.kt

- Sprint 44 read by "Highlights" hid the points above it, and the 4B said no note held them (the loop's dev run,
  2026-11-19).
- "how many words does Arepas have?" got 109, 128 and 63 (the chat probe).

## domain/tools/lookup/SearchTool.kt

- "Study Cards": the 12B linked the contract, not the chart (the developer's thumbs, 2026-12-10).
- "reuniones" is "reunion": the code review of 2026-12-03.
- The code review of 2026-11-22: words kept their quotes, brackets or "¿".

## domain/tools/lookup/TasksTool.kt

- "q tareas tengo pendientes?": the 12B gave a range anyway and undated tasks were left out (suite3 27, batches 13 to
  17o).
- The code review of 2026-11-22: an unread day was left out without a word.
- "tengo algo pendiente con fecha?" asked from 2026-12-12 kept none (batches 13 to 16).
- "What tasks do I have pending?" with a year from today answered "nothing found" (the user suite, 2026-12-08).
- "16 left out…" had the E4B and the 12B at 4 bits look on for dated tasks (suite3 29, batch 17g).

## domain/tools/lookup/TicksApart.kt

- From one side alone the model answered as if the other did not exist (practice of 2026-12-19).

## domain/tools/lookup/TopicNotes.kt

- Told to read the other meetings, the 12B put their decisions in a blank note (held-out 20 and suite 2, 2026-12-16).

## domain/tools/reading/DigestTool.kt

- "summarize all my book notes" gave no book its author nor rating (suite3 26, 2026-12-11).
- The code review of 2026-11-22: a part's failure was not caught and ended the whole turn.

## domain/tools/reading/OutlineTool.kt

- Dune outlined, summarized "a book" (third suite 26, 2026-12-12).

## domain/tools/reading/TextOutline.kt

- Asked how many words a note has, the model said 109, 128 and 63 (the chat probe).

## domain/tools/web/WebSearchTool.kt

- The web search came with #144.
- The region alone brought United States shops to a person in Costa Rica (the web's evaluation, 2026-11-16, "buy soil
  moisture sensor").

## domain/tools/work/AskUserTool.kt

- MAX_OPTIONS: the fifth of seven meetings, or "all of them" after six notes, was cut and could not be chosen (held-out
  19 and suite3 39, batch 21d).

## domain/turn/TurnSetup.kt

- Dogfood 2026-12-07: a page's address was appended to the memory.

## domain/understand/NamedInTalk.kt

- Practice, 2026-12-18: "pensandolo bien dune es un 4" was talked about and told "He registrado que dune es un 4" with
  nothing changed.
- Review of 2026-12-19, step 9: the figure rule (a digit in the message) replaced by the change the request was read
  to ask.

## domain/understand/RequestReader.kt

- The developer, 2026-12-16: requests read once by the model instead of word lists.
- Held-out case 10: a bare yes was given to "a q hora abre el castillo de sintra?"; copies are checked to be the
  person's words.
- First batch's web 1, 2026-12-16: read together, "search how long seeds take" and "add that to my garden plan" were the
  search alone.

## domain/understand/RouterQuestions.kt

- The web's runs of 2026-12-03: told to search, the 12B looked up eight neighbours, clients and students it had rightly
  said the notes do not hold; a person's details were refused only when a note is named as they are.

## domain/understand/TurnRouter.kt

- Dogfood round of 2026-12-08: "créala" after "…quiero guardarlas en una nota nueva" made an empty note.
- First batch's web 5, 2026-12-15: the web offer copied by the model cut a long question, and the notes were searched
  again.
- The developer, 2026-12-07: the web only when the person asks for it.
- The web offer's own request, 2026-12-14: "Busca en internet: como arreglo un iphone" was routed to help, which
  explained how to search.
- Review of 2026-12-19, L7: a failed router call gave NONE, so an ASK turn was offered every skill tool.
- Practice, 2026-12-18: "garden plan in one line pls" wrote the whole note again as a line.
- Held-out 2, batch 20k: "ok ponle un total a la tabla" after two budget questions was routed with them as one, and
  answered. "And in my Recipes folder" alone read as a move (a review).
- Held-out 12, the 12B at 4 bits, batch 18q: shown whole, an overview to be saved ("ok save that" and its 40 lines) was
  routed to ask, and nothing was saved.
- Practice web of 2026-12-17: "look it up online and add it to the note" is often routed to organizing.

## domain/writing/AnswerCited.kt

- Suite3 web 5, 2026-12-13: four tips of a web answer were appended with no link.
- Suite3 web 5, 2026-12-16: tips copied from a page read again had no link, as the answer said them in other words.
- Practice web 6, 2026-12-15: a retyped link "…/melting-point_of_gold" led nowhere.

## domain/writing/AttachedTexts.kt

- The developer's smoke of 2026-11-14: a table of a contract's pros and cons was made up, the note read holding only the
  PDF embed.
- Code review, 2026-11-14: the notes a model wrote about a clipped page are no source.

## domain/writing/CitedOnce.kt

- Dogfood 2026-12-07 and the user suite of 2026-12-08: `[[Arepas]]` after every line of a recipe written from it was
  noise.

## domain/writing/GeneralPart.kt

- The developer's choice, 2026-12-09: "crea una nota con la receta de arepas de queso" had no cheese.
- Practice 11, 2026-12-15: "@general@@" was left in a note.

## domain/writing/KeptSentences.kt

- Held-out 16, 2026-12-11: "Mornings in Lisbon taste like this too." went from Café con leche made a recipe, and no
  check of marks or figures saw it.

## domain/writing/LineEdit.kt

- 2026-12-16: "Harvest from late July." took "Water early in the morning." out with it.

## domain/writing/ListedLine.kt

- Second batch's web, 2026-12-16: a book added to a list of books went under it as a paragraph of its own.
- First batch's web 6, 2026-12-16: three books went to a reading list as plain bullets under "- [ ] [[Dune]]".
- Review of 2026-12-19, T11: a list number of ten digits or more threw as no Int while an append was composed.

## domain/writing/NoteRewriter.kt

- Review of 2026-12-11: a part left out or cut short by the reply's limit is text lost.
- The developer's feedback, 2026-12-10: "sin los números de página" took "13" out of "Page 2 of 13", and the contract
  was refused.
- The developer's use of 2026-12-10: a contract of 2,444 words was refused whole.
- Held-out 16, 2026-12-11: Café con leche made a recipe lost "Mornings in Lisbon taste like this too." and was refused.

## domain/writing/NotesWriter.kt

- Live web suite's 5, 2026-12-13: a note of companion plants with fifteen links was cut before its basil.
- Dogfood, 2026-12-07: a list of books "with its author" was written without one, each author in its frontmatter.

## domain/writing/PageCited.kt

- Held-out web 5, batch 17b, 2026-12-12: the 12B left a callout of conflicts with no link.
- Held-out web 5, 2026-12-15: seventeen plants of one page were a table with no source.
- First batch's web 4 and 6, 2026-12-15: a line of opening hours says too little to be cited alone.
- Practice web 3, 2026-12-16: cooking times read in Spanish and added in English had no link.
- Practice web, 2026-12-18: a book's title found for a list ("La quinta estación").
- Review of AnswerCited, 2026-12-13: a task's date or a block id would be cut off by a link.
- Review of the cut, 2026-12-13: two shortened words of a short line would be shared by chance.
- Suite3 web 5, batch 17w, 2026-12-13: "pinch" vs the page's "pinching"; first batch's web 1, 2026-12-15: "Germination:
  6-14 days (at 80°F)".

## domain/writing/PageLinks.kt

- Live web suite, 2026-12-12: the model retyped an address as `…-a-lisbo.html`, and the link led nowhere.

## domain/writing/PageProgress.kt

- The developer's request of 2026-11-13: a documentation takes minutes to clip.

## domain/writing/PageSources.kt

- Live web suite, batch 12, 2026-12-12: the model named pages as plain sites ("Rome2rio.com") or left one out.
- Review of 2026-12-19, step 9: the sources heading's six words replaced by what its list holds (links, sites).

## domain/writing/Placeholders.kt

- Practice web, 2026-12-17: "Plant in [Sowing Month]".

## domain/writing/ReadNote.kt

- 2026-12-14: today's daily note, empty, was said to be a scanned PDF.

## domain/writing/RewriteKept.kt

- 2026-12-07: the developer's Arepas lost its picture in a rewrite.
- User suite, 2026-12-09: the summary's `[[Dune]]` under its text was dropped from its table.
- Practice, 2026-12-17: a list put in alphabetical order came back with every box ticked, and was refused.

## domain/writing/SiteLinks.kt

- Held-out web 5, 2026-12-15: the 12B wrote sites bare, or as notes (`[[garvillo.com]]`) whose brackets were then taken
  out.

## domain/writing/TextParts.kt

- Code review, 2026-11-13: all of a pasted text past the first part was dropped, and nobody was told.

## presentation/ChatPanel.kt

- The side panel's Chat is roadmap 3.3, design A.

## presentation/model/AnswerMarkdown.kt

- The developer's smoke of 2026-11-13: the model writes Markdown, which showed raw.

## presentation/model/ChatAction.kt

- A request that only showed a note leaves nothing to go on with: the developer, 2026-12-14. A change made still may be
  gone on with: "sapiens también" after the five-star books were moved (held-out 15); "agenda: …" after the meeting note
  (held-out 20).

## presentation/model/ChatEntry.kt

- The private-person web refusal (`isPersonWithheld`): holdout web 6, 2026-12-12.

## presentation/model/ChatGoal.kt

- A turn's goal told by the code from the router's work and the skill's tools: the developer, 2026-12-07.

## presentation/model/ChatIntent.kt

- Save as note under an answer (`OnAnswerSave`): the developer's design B, 2026-12-10.

## presentation/model/ChatState.kt

- The place told only once added (`isPlaceShared`): 2026-12-14.

## presentation/model/EntryTurns.kt

- A chart kept by its file and its text, chains joined ("A -> B; C"): the dogfood round of 2026-12-08.

## presentation/model/FollowUps.kt

- Follow-ups after an answer: the developer's request of 2026-11-13.

## presentation/model/TaskLines.kt

- A move made again folded into one line ("Read the CV ×3"): a list of the same line seven times said nothing (the
  developer, 2026-12-07).

## presentation/view/ChatActionCard.kt

- Each of several changes can be left out before Do it: design C, the developer's pick, 2026-12-14.

## presentation/view/ChatClipProgress.kt

- Clip progress in the chat: the developer's request of 2026-11-13.

## presentation/view/ChatDropZone.kt

- The drop zone's look: the developer's choice of 2026-12-14, design C.

## presentation/view/ChatFeedback.kt

- The thumbs under a finished turn: the developer's design B with C, 2026-12-09.
- Save as note beside the thumbs: the developer's design B, 2026-12-10.

## presentation/view/ChatFollowing.kt

- Following the newest answer: the developer's smoke of 2026-11-13 (the chat did not follow the text).

## presentation/view/ChatFoundSources.kt

- The web sources to approve before any is read: chosen by the developer on 2026-11-15.

## presentation/view/ChatLineChange.kt

- A changed line on the card: roadmap 4.2, design B.

## presentation/view/ChatMessages.kt

- Question bubble right, answer left: the developer's request of 2026-11-14; 7B's bold heading over the answer read as
  one voice.
- The thin line between turns and the answer as the note's own text: macOS redesign 7B.
- Every web search offers to keep what it said as a note: the goal of 2026-12-08.

## presentation/view/ChatNotFound.kt

- "I couldn't find this in your notes" and what to do about it: the developer's request of 2026-11-13.

## presentation/view/ChatSectionQuestion.kt

- "I found 23 links on this page": the developer's request of 2026-11-13.

## presentation/view/ChatSources.kt

- Sources one per line as a document's references: macOS redesign 7B; the notes apart from the web: the developer,
  2026-12-07.

## presentation/view/ChatTasks.kt

- An answer's steps folded under one line: the developer, 2026-12-07.

## presentation/view/ChatWorkChips.kt

- The place dimmed with "+" until clicked: the developer's choice of 2026-12-14.

## presentation/viewmodel/ChatActions.kt

- One Undo at a time, reading the card as it is now: the code review of 2026-11-22 (a second Undo while the first ran
  undid the plan twice, and the card it had undone said it failed).

## presentation/viewmodel/ChatAgent.kt

- Never Notekea's own folder in the names the model is told: "make_cards" of the folder Notekea, dogfood 2026-12-07.
- What the person asks to remember is kept at once: a card to confirm left it unkept (the developer, 2026-12-10).
- A line kept at once answered by the code: the model's reply still asked to confirm (third batch case 38, 2026-12-11).

## presentation/viewmodel/ChatAnswering.kt

- A turn that made no card leaves the card it replaced waiting: the review of 2026-12-19, P2 (left Replaced, it had no
  Do it and was kept as cancelled).
- A message that only goes on with the request before it ("créala"): dogfood 2026-12-08. One that asks to keep the
  answer before it ("ok save that") does what Save as note does: the developer, 2026-12-10.
- "conecta las notas relacionadas" after "abre la nota de Python" opened it again: the developer, 2026-12-14.
- "dale" taken as the web offer's answer: the notes were searched again (practice web 3, 4 and 12, 2026-12-15).
- The waiting card replaced: "créala" with it waiting was told it was proposed already, and nothing was made (the Mac
  probe, 2026-12-08).

## presentation/viewmodel/ChatAsking.kt

- Asking again of the entry's own note or folder, though another is open: the code review of 2026-12-01.
- An unexpected failure is not the model's: the code review of 2026-12-01 (any failure hid the chat as a failed model);
  kept in the history either way: the review of 2026-12-19, P6.

## presentation/viewmodel/ChatEntrySteps.kt

- Steps listed with a check and what is going on: the developer's smoke of 2026-11-13.

## presentation/viewmodel/ChatKeeping.kt

- One history write at a time, the newest last on disk: the code review of 2026-12-01.
- `compactIfIdle` sets `compaction`: run in place it left it unset, a second one ran beside it and cleared Compacting
  early (the review of 2026-12-19, P7).
- Compacting only while it runs: the Auto-Test on the real app, 2026-11-11, found it stuck on Compacting.

## presentation/viewmodel/ChatOffers.kt

- A follow-up under an older answer acts on that answer: the review of 2026-12-19, P3.

## presentation/viewmodel/ChatSiteSearch.kt

- Site search offer: the developer's request of 2026-11-13.
- No clip while a turn answers: the code review of 2026-11-22 (both ran, and Stop ended the wrong one).
- A stopped clip answer is not written as not found or answered: the code review of 2026-11-22. Stopped before it
  answered, it keeps its pages for Retry: the review of 2026-12-19, P5 (they were lost, with no Retry).
- Nothing clipped is the clip's failure: the code review of 2026-12-01 (offline, it said not found, with no error and no
  retry).

## presentation/viewmodel/ChatTranscript.kt

- A step's text whole in the transcript: cut, it hid half the cards (suite3 16, 2026-12-12).
- A new note's text whole: "writes Focus.md" alone hid what the card proposes to write (a fresh batch, 2026-12-13).

## presentation/viewmodel/ChatViewModel.kt

- A clip's model failure shows on the model as a turn's does: the review of 2026-12-19 (L5).

## presentation/viewmodel/DoneAgain.kt

- "ponlo también en la nota del launch" added the task to 1-1 Ana a second time: fresh 8, batch 20c.

## presentation/viewmodel/RememberedReply.kt

- The code writes the reply of lines kept at once: the model's "Please confirm to finalize" over a line already kept
  (third batch case 38, 2026-12-11).

## presentation/viewmodel/SavedAnswer.kt

- Citations kept as links when an answer is saved: "ok save that" saved nothing (the held-out suite of 2026-12-10).
- A web page's answer can be saved with its links: "save that to a new note" found no page to write from (practice web
  11, 2026-12-15).
