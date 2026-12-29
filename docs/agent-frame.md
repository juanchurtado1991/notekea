# The task's frame

The first step of every turn of the loop that works on notes: what the task means, settled before anything is done.
One rule holds it together: **only what the person chose, or one full match, is settled. Several that fit alike are
the person's to choose, with one click.** What fits only in part is the model's to pick, or none, and that pick is
forced on no change.

## 1. The candidates (`FrameCandidates`, `TurnFrames`)

Found by the code, in this order: the notes the person chose, those the memory links for the task's words, the open note
and those the chat's last answer wrote, changed or cited, those whose name writes the day the task tells, those whose
name or folder shares a word with it, and those the search finds. The model is shown the first 10, and 4 more that share
a name with one of these; the code looks at every note the task names, past those too (`FrameGroups.wholeOf`). Only what
the person wrote is read for names (`TurnTask.own`), never what the app asked. The notes the request itself names
(`TurnTask.request`) come before those named only by what came with it, an answer to keep, a file or the pages ticked,
and the day is the request's alone. Each comes with its entries: list items,
tasks and table rows, with the heading they are under. No word list says what a task means, nor which endings a
language has: a word finds another it starts, or that starts it, two letters longer at most ("cita", "citas"). As that
finds "Luisa" for "Luis" too, a word only alike opens a choice, and the code alone never settles one by it. A note or a
line that writes the word itself does not end that choice for one that inflects it ("Rechnung Strom" and "Rechnungen
2026" for "die Rechnung"), unless another word tells it. A note the
memory names is shown also when the task says that name with other small words ("my garden budget").

## 2. How many things (`FrameQuestions.countOf`)

The model is asked, from the task's words and the memory alone, with no notes shown: one, several, every or none; the
task's own words for the thing and what else tells it apart; whether it is a whole note, an entry already written in
one, or something new. Nothing else is asked there: one field more moved the others.

The words without one that only says it is a note, "the shed" for "the shed note", are a question of their own
(`FrameQuestions.calledOf`), and none are left when it only points at one ("that note"). It is asked once, of a task of
one thing with no note clicked, before the words are looked for in any name, and not when they are a name as they are
(`NoteNames.isNamed`): one note's path and title write them all, and a word alone is its whole name, or a name of the
memory does. Of something new it is always asked: a name with a word for a note is of one there is. The code takes only
those the task's words have (`FrameCountReply.name`), all when it is not read, and looks for all the words first: "the
meeting notes" is Meeting notes. A first reply that cannot be read is no frame, and nothing is held back for it.

- **Several:** the model lists the notes the task names.
- **Every, none:** nothing more is asked.
- **One:** the next steps.

## 3. Which note (`TaskFramer`, `FrameGroups`, `FrameSettlers`)

The set is the candidates whose names write the task's words for its thing. One note alone is it when its name and
folder write all of them ("focus time vs meetings" is not the template Meeting), or the thing is a line in it.
But when a line is to be changed and its words the note does not write are all in one line of another, nothing is
settled and the model picks: "the 'book the flights' task" is in the trip's note, not in the one called
Tasks. Of several, one is meant only when:

1. the person chose it, asked which, now or for an earlier message the newest goes on with, saying no other thing. This
   is looked at before the set is made, as a note renamed since is not in it; when the newest message writes a word of
   another note's name, the model picks between them;
2. its name writes the day the thing is told by ("yesterday's meeting"), or a word or a number of its own name or
   folder that the words for the thing write ("the work budget", "ADR-015") and no other name does, in another form
   either: "the invoice" is not settled between Invoice and Invoices. When every name writes a day and none that
   one, nothing below is looked at: they are asked;
3. a line of the memory names it ("Laura" is [[Laura Castro]]);
4. it is the one note of the set that is open or that the chat's last answer worked on, and the task says
   nothing else to tell its thing apart ("the other budget" is not the one open), its name writes each word and number
   said, or its text does for an item in it, and no other name of the set writes one more exactly: "Luisa" is not Luis,
   nor "the budget" Budgets, open beside Budget (`SaidThing`);
5. the model says the task says a name of the memory with other small words, asked when nothing else tells its thing
   apart (`FramePrompts.NAMED`), and only of the names one of whose words the task writes itself.

A word of the rest of the request that names one ("add the work laptop to the budget") is a hint: the model is asked,
and the note is meant only when it picks it too, as a guess. What the lines of the notes write is no hint: of several
gradebooks that fit, the person says which, though one alone writes the pupil.

A word the names, the folders or the titles write only alike ("recipes" and Recipe, but "Luis" and Luisa too) puts a
note in the set and does not settle it, until it is known to be the same word or another (`SameWords`). When the code
would read one note if every such word were the same and another if none were, the model writes the basic form of each,
once, as for a line (§5, `NoteForms`). Those of one form are taken for the word itself:
"la receta de lasaña" is Recetas/Lasaña, not Compras/Lasaña. With two forms the word is not of that name at
all: "Luisa" is the note Luisa, and Luis is no choice. With none read it stays unknown, and the note is the model's to
pick, or the person's.

A number said for the thing must be in the name for the words to settle it: "sprint 48" is not Sprint 47, though it is
the only one. One of its day is not looked for, nor, for an item, one the note's text writes. A note chosen for an
earlier message and gone since, renamed or deleted outside the chat, leaves the one its words fit now to be asked about,
alone as it may be (`TaskFrame.isChoiceGone`).

Otherwise the set is **open**. Only things of one kind are left open, those of one folder or one name: a meeting with
Marco and the note on Marco are no choice. The vault's root is a folder too: two Lauras there are a choice. As no folder
tells the kinds apart there, a note whose name writes another's whole name and more ("2026-10-28 Marco Brandt" beside
"Marco Brandt") is about it, and no choice; two meetings with him are one (`FrameGroups.rivalsOf`).

When no name fits, or those that do are of different kinds, the model picks the note the task is about, or none; first
among the notes the chat is on, when the task names none, with those whose names write some of its words
(`FrameGroups.writingAnyOf`). A request that only points at its note is given no set and no such names, or "that note"
would be Related notes; so with a question that points at the open note. That pick is marked as a guess
(`TaskFrame.isGuessed`), and no turn is held to it, unless the
words for the thing fit that note alone, one of them as its name writes it ("my recipes, please" for Recipes,
`FrameGroups.aloneOf`), and hold no word with a capital, which may be a name: "Luis's phone" may be a line of Contacts,
not the note on Luisa. A note picked that has namesakes, or that a name in the task ties
to others of its kind, is a set too, and goes through the same rules.

## 4. Which entry (`CandidateLines`)

Only for a change to an entry already written. The **thing** is what the request is about, "the dentist" in "move the
dentist to 11:00". The code reads the rule in this order.

**The words that may tell a line** (`RequestWords`) are those of the newest message and of what was typed as an answer:

- those of four letters or more for the thing, and any other as long that opens no sentence ("Mark the invoice as paid"
  is not of Mark's line) and is no commoner, in the notes shown, than the commonest word that names
  the thing and its note: "labour" does beside "budget", and "with", in many more, does not. A short one never
  does:
  no count tells "gym" from "the" in short notes;
- its names and codes, where the line writes them as such: "at 10" is at 10:00, but "to 3", outside the thing, is no part
  of 3:30; the first word of a sentence is no name, but for a short one
  of the thing that a line of the note writes with a capital, and neither the notes shown nor the request write
  without: "Ana's invoice is paid";
- of the words for the thing, not those the note's title writes too, as it is over every line;
- the day or the month in the words for the thing ("the december session"), by the line's date, never the day it is
  moved to. It is read as every other day is (`DatePhrases`); one it does not read ("last week") tells nothing.

**What a line writes of them** (`LineWords`), itself or by its headings: all; those of the thing; and of those, the day,
the names and the codes, which point to one line, as the plain ones do not. It writes a word as it is, or does not write
it. One alike ("tomato" for "tomatoes", but "Luisa" for "Luis" too) is not written until both have one basic
form (§5).

**Which lines fit** (`CandidateLines.fitting`): those that write words of the thing, or some alike, unless another has the
same ones and more; of those, the ones that write each as it is, when any does; or every one when none has any. One that
fits alone and writes every word of the thing is settled (`isWhole`): "Luis" is settled beside "Luisa", and "luis" does
not settle Luisa's.
Several are open; and one that fits alone and is not whole opens them all, as it is only the nearest (`MeantEntries`).

**The rivals of a changed line** (`CandidateLines.rivalsOf`), those it is not told from, for one of three reasons (when
a line is asked about, and when it is not, is listed whole in `UnsettledEnd`):

- the other writes every word of the request it writes: of "Lena's payment", Lena's of May and of June. When it writes
  none that tells a line, but the request says all its words, figures aside, only another said whole is, or one that
  writes them all too ("Garden shed"): "garden spend is now 180" says "Garden | 300", and "with" does not say "Oven with
  hood". All of them short, as "gym", they say none;
- the other writes a word of the thing that no changed line does: of "the garage invoice", a garage door and a plumber's
  invoice. Not when the changed line points further, by its day, a name or a code;
- the changed line has a word only alike one of the thing: with Luisa's changed for "Luis's visit", every other is its
  rival, and so with Berta's for "Bertas", or the tomato's for "los tomates", until the model says it is one word.

A line the person chose has none, and while one is chosen the second reason holds for no line.

The model is never asked which: it is told the open line the request names, if one alone (`CandidateLines.named`),
without being held to it, and what it changes is looked at when the turn ends (§5). The same line under two headings is two
entries, each offered with its headings. Twelve are offered at most, of dated ones the nearest to today, and the question
says when there are more; those not offered are open too (`FrameTarget.offered`).

An entry chosen goes on being the one in the messages that go on with it ("better on Saturday"), also once its card
changed it (`TurnTask.changedBy`), until one says another thing ("the haircut"). When the newest message writes a word or
tells the day of another line, which the chosen one does not ("and Berta's to the 30th"), both are open; the words of the
earlier messages displace nothing.

It is the line `change_line` and `complete_task` act on (`TaskFrame.entryOf`): a call that copies it wrong is
still of it, and one of another line of the note is refused, naming the one chosen, unless the task's words name that
line too. Where it is comes from its headings
(`LinePlace`): it is looked for under them alone, above the first heading when it has none, and in the whole note only
when that heading is gone and the line is written once. A line in several places that nothing settled is not changed:
the model is told each with its headings, which both tools take back as the line, to call again or to ask, unless the
task means every one. What each stands for is kept with the question (`TurnWork.offered`).
Three readings are kept apart. **A choice:** the person's answer is a line only when it is one of the lines the question
offered, as the note writes it (`MeantEntries.linesAsked`); an answer in free words ("Milk", to "To what?") never is.
**A copy:** the model's, of a line it was shown, is matched whole first, then without its marks, then without its dates
and Markdown, with or without its headings; several alike are none (`LinePlace.copied`). **Words:** those that only hold
some of a line's are `TaskMatch.closest`'s, and never read a line already meant. Do it reads none: it acts on the card's
own line, its date with it (`TaskMatch.writtenAs`), or says it could not. When the request only marks a task done, the
lines open are the tasks still to do (`TaskFrame.ofOpenTasks`).

## 5. The question (`EndQuestion.askedOf`)

The code asks it, in the language of the reply, with the notes or the entries as buttons. A note is offered by its
path, with its title when that says what its name does not.

- **Notes open:** the turn ends with the question before any step of the loop (`RunTurnUseCase`), when the request
  changes a note there is. A question risks nothing: it reads each of them, and says which note each thing is from
  (`TaskFrame.ofReading`).
- **Entries open:** the turn works until it ends, as only then is it known what it changes (`UnsettledEnd`):
  1. Once the person clicked a line, nothing more is asked of that request: the card shows every line it changes.
  2. Each line changed (`ChangedLines`), open or not, is asked about with its rivals (`TaskFrame.doubting`), but for one
     offered before and answered in words. One of a note the frame does not mean is told from the lines of that note
     (`TaskFrame.on`), when the request means one line. Nothing is asked when the request means several things, nor of
     the line that was settled before the turn.
  3. With no line changed, those the frame left open are asked about: when the turn added to their note a line nobody
     asked to add; or changed nothing, unless it worked on other notes alone and none of them writes a word of the
     thing.

  A change is to the line it writes over; to an entry it writes again in a heading or a paragraph
  (`ChangedLines.copiedIn`); and, in a note written again, to each entry with no line left of exactly its
  words in their order, copies counted. A heading, the order and the marks (a list made a table) are no entry's.
- When the model asks with nothing to choose from, the question is the code's.

Before a changed line is asked about, the model says what the code cannot know of the words (`LineDoubts`), and the same
rule judges again. First, when a line of the note has a word alike one of the thing, the basic form of each: "tomatoes"
and "tomato" have one, and the line writes it; "Luis" and "Luisa" do not, and it is asked about. The code compares the
forms: asked whether two words are one, the model does not know.

A request in another language than its note writes no word of the line it changes, but one that every line has, as the
title over them. Just before asking for want of any other word (`CandidateLines.isUnsaid`), the model is asked which
languages the note and the request are in and, when they are two, for the request and its words for the thing translated
into the note's (`LineDoubts`). It is not shown the note for that, or it would copy a line. The same rule then judges by
the words of both. "La cita" is "the appointment", which no line writes, and is asked; so is what follows a reply that
cannot be read. The words for the thing and the lines chosen are those the frame was built with: only the words are
added to.

What a change touches is marked among its alikes, and the code counts (`ChangeMarks`). It is the one rule of a change to
one thing at the end of a turn, for a note as much as for the place of an addition or a line the rule above asks nothing
of, and it is only looked at when neither the request's words, a click, the memory nor the open note settled it, so an everyday change costs no call:

- **A note** that was changed whole, renamed, tagged or deleted, and that the model picked by itself, as it does when no
  name fits and there is no frame: it is shown with those the frame was shown and the rest of its folder, each by its
  path, its properties and its first line. With no frame, the one note of the last answer is the one meant, and is not
  asked about; nor is the one whose whole name the request writes, two words or more, when it names no other
  (`SaidNote`).
- **A line** the rule above asks nothing of. The marks only add a question to that rule's: they take none away, nor any
  of its options. A paragraph, which that rule tells from the entries of its note alone, is shown with every line there
  that writes something, and no heading, rule or row above a rule. A task marked done, in a note that nothing settled, is
  shown with every task open in the vault, each with its note. (With the marks deciding of every line, 24 of 874
  requests of the pools lost their question or the right line of it, and 7 lost a needless one: 12B, 2026-12-28.)
- **The note an addition goes to**, a text or a task, that the model picked by itself: it is not asked about when the
  request tells it by its day ("add to yesterday's journal") and no other note is of that day, by the words beside the
  text it adds (`SaidNote`). Else it is shown as a changed one is,
  and asked about in words of its own. A note the request names, a new one and today's,
  as the vault's settings place and name it (`DailyNoteCheck`), cost no call.
- **The list or table an item or a row goes to** (`PlaceMarks`), when the note has two or more: each is shown by its
  heading and its first three lines. One marked is where the item goes (the code puts it under that heading), and the
  turn that wrote it under another is asked between the two. Two or more marked, none, or marks that cannot be read,
  asks: an item goes to some list, so "none" says the request does not tell which. Only the places of its kind are
  looked at, a list for an item and a table for a row, and with no heading written the only one is where it goes, with
  no call. Written under a heading that holds none of its kind, it stays there. The one clicked is where it goes,
  whatever the turn wrote. It is put under the heading's own lines, before the headings under it.

Each kind of change is looked at by itself, whatever else the turn does. When a request of one, not settled, gets the
same change on several notes, they are the ones offered, with no call. An option of a line that another note writes says
its note, and its headings too when the note writes it twice.

The model marks each "yes" or "no", all in one call (`MarkQuestion`), in whatever language the request and the notes
are. Two or more marked are the buttons of the question, and so is one marked that is not the one changed; the one the
turn was about to change is always among them, marked or not, however many there are. The one changed alone asks
nothing. With no line marked, or a reply that cannot be read, the lines no word tells apart are asked about; with no note
marked, the change goes to its card. A turn asks each kind in this list twice at most, so that the
calls of one never leave another unasked, and never the same one twice. Several notes are not marked here: the card
marks them (`ProposalReview`) and `ConditionMembers` looks at them.

**One note read as every one** (`OneOrMore`): the frame reads "delete the note in the Trips folder" as every note there.
When it says every one, and the changes reach two notes or more, the model is asked by the grammar of the request, once,
whether the person speaks of one or of more. Any reply but "more", one that cannot be read too, asks which, with those
notes as the buttons, by the same question; `ConditionMembers` then reads none. In the bench (12B, 2026-12-28) it asked
about 12 of 13 requests of one note, in eight languages, and for nothing about 1 of 19 of all ("borra todo lo que está
en la carpeta Clients").

The words of the two questions are not the same: each was measured best for its things (12B, 2026-12-28), on requests
that fit several and as many that fit one. Of notes, 1 of 13 was not asked about and 0 of 13 for nothing, where the
rules before it had 13 and 0; of lines, 1 of 14 and 1 of 14, where they had 6 and 4. It took 54 calls, and they 189.
Of the notes an addition could go to, 0 of 15 were wrong; of the lists and tables, 0 of 8 when the place was told or its
content fits one, and of 4 that fit several, 2 had none marked, which is why none asks.

Limits known: of more alikes than one question holds, the last are neither marked nor offered, and the question says
there are more only when some marked were left out of the buttons. "Tag the note in the Corsi folder", which names a
folder and nothing else, is marked in one note where several fit. Where a language marks no plural (Japanese, Chinese),
"the note in the folder" is read as all of them, and the card lists them. Which row an amount is added to ("add 20 to the jars table") is not asked:
no wording told it from a new row, as none is marked in both (3 of 3 missed). A list is not asked about when the text
added is no item nor row, when one of the note's lists is under no heading or under a title written twice, as the item
could not be put there, nor for a task, which goes after the last open one. A line changed in a note the model picked is
not told from the like line of another note, unless it is a task marked done.

When the request is read as a change of what is there, and as nothing to add (`Asked.isToAdd`), a task added whose very
text the note has still to do is told to the model once, with its line, which it may change instead
(`HeldAlready.taskOf`), before any other reason not to add it. `add_task` stays among its next tools, and called again it
adds the task. A request read as one to add something is told nothing, nor is one that could not be read.

What each option stands for is kept with it (`Chosen`: the note's path, the line and its headings), so it is never
looked for again in the text. The choice goes on with the earlier request, and settles it whatever the names are. An
answer typed instead ("the second") that settles nothing is not asked the same again: the loop is told what was offered,
in order, and works with the answer (`TaskFrame.isAsked`). If it then changes a note that was not offered, that one is
marked among those that were too, beside what the frame reads in the answer alone. Whether what is typed is an answer at
all, or a request of its own to work on alone, the model says (`TurnRouter.answeredOf`). The question, its options, what
they stand for and its request are kept in the chat's history (`TurnAsked`), so it can be answered, and gone on with,
when the chat is opened again. For notes, the task's words are offered to the memory with the note chosen
(`TaskFrame.rememberingOf`).

## 6. What the loop is held to

| Frame | What the loop does |
|---|---|
| One, settled | Work that only answers is not offered `ask_user` (`OfferedTools`), unless the note is the model's own pick. A change to another note it was shown (not one a new note is written from) is held once, and an answer from one while the note meant is unread has the loop read that note (`MustRead.concludedOf`), unless the note is the model's own pick (`FrameChoice`). The other notes of its name are neither shown nor read by the tools that look, but for one the task names too (`TaskFrame.namesakes`); the tools that change see the whole vault, and a change to a namesake is asked about unless the request, a choice or the open note says it, whatever the count, and never as the call names them all (`Namesakes`). An answer typed to that question proves the one it names; one that names none is asked once more, then nothing is changed. A second new note is held once (`NewNoteCheck`) |
| Several | A shared name is read as each of them (`SharedNames`). When they are the notes a question's words fit, an answer with one of them unread is held once (`MustRead.fittingOf`) |
| Every | Never asked which, unless the request speaks of one note and several would change (`OneOrMore`). Before a change to them is proposed, the notes the model chose, and those beside them, are each read and looked at against the condition (`ConditionMembers`) |
| None | A second new note is held once (`NewNoteCheck`) |

The loop's prompt says the frame in one line (`TaskFrame.described`). A memory line that names a note the task does not
mean is not given (`TurnSetup.memoryOf`).

## Cost

One model call per turn, with no notes shown; one more when no name fits, with 14 candidates of about 1,000 tokens; one
short one when several fit and the memory names one of them; one
when the rest of the request names a note by its name; and one short one when a question back is
answered by typing.