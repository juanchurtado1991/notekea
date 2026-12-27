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
the person wrote is read for names (`TurnTask.own`), never what the app asked. Each comes with its entries: list items,
tasks and table rows, with the heading they are under. No word list says what a task means, nor which endings a
language has: a word finds another it starts, or that starts it, two letters longer at most ("cita", "citas"). As that
finds "Luisa" for "Luis" too, a word only alike opens a choice, and the code alone never settles one by it. A note or a
line that writes the word itself does not end that choice for one that inflects it ("Rechnung Strom" and "Rechnungen
2026" for "die Rechnung"), unless another word tells it. A note the
memory names is shown also when the task says that name with other small words ("my garden budget").

## 2. How many things (`FrameQuestions.countOf`)

The model is asked, from the task's words and the memory alone, with no notes shown: one, several, every or none; the
task's own words for the thing and what else tells it apart; whether it is a whole note, an entry already written in
one, or something new; and whether it only points at its note, naming none ("that note"). A reply that cannot be read is no frame, and nothing is held back for it.

- **Several:** the model lists the notes the task names.
- **Every, none:** nothing more is asked.
- **One:** the next steps.

## 3. Which note (`TaskFramer`, `FrameGroups`, `FrameSettlers`)

The set is the candidates whose names write the task's words for its thing. One note alone is it when its name and
folder write all of them ("focus time vs meetings" is not the template Meeting), or the thing is a line in it. Of several, one is meant only when:

1. the person chose it, asked which, now or for an earlier message the newest goes on with, saying no other thing. This
   is looked at before the set is made, as a note renamed since is not in it; when the newest message writes a word of
   another note's name, the model picks between them;
2. its name writes the day the thing is told by ("yesterday's meeting"), or a word or a number of its own name or
   folder that the words for the thing write ("the work budget", "ADR-015"). When every name writes a day and none that
   one, nothing below is looked at: they are asked;
3. a line of the memory names it ("Laura" is [[Laura Castro]]);
4. it is the one note of the set that is open or that the chat's last answer worked on, and the task says
   nothing else to tell its thing apart ("the other budget" is not the one open);
5. the model says the task says a name of the memory with other small words, asked when nothing else tells its thing
   apart (`FramePrompts.NAMED`), and only of the names one of whose words the task writes itself.

A word of the rest of the request that names one ("add the work laptop to the budget") is a hint: the model is asked,
and the note is meant only when it picks it too, as a guess. What the lines of the notes write is no hint: of several
gradebooks that fit, the person says which, though one alone writes the pupil.

Otherwise the set is **open**, also when a word of the task is another form of a rival's folder ("la receta de lasaña"
with Recetas/Lasaña and Compras/Lasaña). Only things of one kind are left open, those of one folder or one name: a meeting with
Marco and the note on Marco are no choice. The vault's root is a folder too: two Lauras there are a choice. As no folder
tells the kinds apart there, a note whose name writes another's whole name and more ("2026-10-28 Marco Brandt" beside
"Marco Brandt") is about it, and no choice; two meetings with him are one (`FrameGroups.rivalsOf`).

When no name fits, or those that do are of different kinds, the model picks the note the task is about, or none; first
among the notes the chat is on, when the task names none, with those whose names write some of its words
(`FrameGroups.writingAnyOf`). A request that only points at its note is given no set and no such names, or "that note"
would be Related notes; so with a question that points at the open note. That pick is marked as a guess (`TaskFrame.isGuessed`), and no turn is held to it, unless the
words for the thing fit that note alone, one of them as its name writes it ("my recipes note" for Recipes,
`FrameGroups.aloneOf`), and hold no word with a capital, which may be a name: "Luis's phone" may be a line of Contacts,
not the note on Luisa. A note picked that has namesakes, or that a name in the task ties
to others of its kind, is a set too, and goes through the same rules.

## 4. Which entry (`AskedLine`)

Only for a change to an entry already written. One rule says whether the request tells a line from the others: of the
request's words, those the line writes, itself or by its headings, are not all written by another line too, and no other writes a word of the thing it does not ("the garage invoice",
between a garage door and a plumber's invoice). A line that writes none is told from no other. One the person chose is
in no doubt. The words are those of the whole newest message and of what was typed as an answer,
of these kinds. The long ones for the thing count, and a name or a code the line writes as one; the first word of a sentence is no name. Any other long one
counts when no more lines of the notes shown write it than the commonest of the words that name the thing and its note:
"labour" does beside "budget", and "with", in many more, does not. A short one never does: no count tells
"gym" from "the" in short notes. Of the
words for the thing, its day, its names and its codes say which one, and the others only what kind: a line that writes
more of the first is told from one that writes only the others ("my visit of the 28th about the lease", beside a line
that writes the lease on another day), and never the other way round. A day or a month in the words for the
thing ("the december session") tells apart by the entries' dates, never the day it is moved to. It is read as every
other day is (`DatePhrases`), "next week" is any day of it, and a weekday alone the last one or the coming one. A day it
does not read ("last week") tells none apart, and is asked.

A line told by a word only alike has for rivals the lines that write that word too, as it is or alike: with "- Tomate
2 kg" and "- Pan 1", "los tomates" asks nothing, and the card shows it. One that writes only alike a word the request has
with a capital, which may be a name, is in doubt with every other: "Luisa" for "Luis", and so "Berta" for "Bertas", as no
list of endings tells the two apart. No such doubt comes from the word that opens the request ("Mark"), from one alike a
word the request itself writes, nor from one every line writes, as those under "## Termine" do. The frame settles an entry
only when it alone writes every word said for the thing, each as it is but for those every line writes, and is in no
doubt (`AskedLine.isWhole`): "luis", with no capital, does not settle Luisa's. Else those
that write most of them are open, or every one. The model is never asked which: it is told the open line the request
names, if one alone (`AskedLine.named`), without being held to it, and what it changes is looked at by the rule when the
turn ends (§5). The same line under two headings is two entries, each offered with its headings. Twelve are
offered at most, of dated ones the
nearest to today, and the question says when there are more; those not offered are open too (`FrameTarget.offered`). An entry chosen goes on being the one in the messages that
go on with it ("better on Saturday"), also once its card changed it (`TurnTask.changedBy`), until one says another thing
("the haircut"). When the newest message writes a word or tells the day of another line, which the chosen one does not
("and Berta's to the 30th"), both are open; the words of the earlier messages displace nothing. Words that tell a day are answered by the line's date (`AskedDays.words`).

It is the line `change_line` and `complete_task` act on (`TaskFrame.entryOf`): a call that copies it wrong is
still of it, and one of another line of the note is refused, naming the one chosen, unless the task's words name that
line too. Where it is comes from its headings
(`LinePlace`): it is looked for under them alone, above the first heading when it has none, and in the whole note only
when that heading is gone and the line is written once. A line in several places that nothing settled is not changed:
the model is told each with its headings, which both tools take back as the line, to call again or to ask, unless the
task means every one. What each stands for is kept with the question (`TurnWork.offered`).
Three readings are kept apart. **A choice:** the person's answer is a line only when it is one of the lines the question
offered, as the note writes it (`TaskFramer.linesAsked`); an answer in free words ("Milk", to "To what?") never is.
**A copy:** the model's, of a line it was shown, is matched whole first, then without its marks, then without its dates
and Markdown, with or without its headings; several alike are none (`LinePlace.copied`). **Words:** those that only hold
some of a line's are `TaskMatch.closest`'s, and never read a line already meant. Do it reads none: it acts on the card's
own line, its date with it (`TaskMatch.writtenAs`), or says it could not. When the request only marks a task done, the
lines open are the tasks still to do (`TaskFrame.ofOpenTasks`).

## 5. The question (`TurnEnd.askedOf`)

The code asks it, in the language of the reply, with the notes or the entries as buttons. A note is offered by its
path, with its title when that says what its name does not.

- **Notes open:** the turn ends with the question before any step of the loop (`RunTurnUseCase`), when the request
  changes a note there is. A question risks nothing: it reads each of them, and says which note each thing is from
  (`TaskFrame.ofReading`).
- **Entries open:** the turn works until it ends, as only then is it known whether the change is to an entry. It is the
  question when the turn changes nothing, writes the note again, or changes a line, open or not, an entry or a
  paragraph, that the request does not tell from others: that line and those are offered (`TaskFrame.doubting`). Each
  change is looked at, whatever the others are, in the note its line is in: one of a note the frame does not mean is
  told from the other lines of that note (`TaskFrame.on`), when the request means one line. Nothing is asked for what the request asks to add (its reading, `AskedChange`), nor for a
  heading put in other words (`UnsettledEnd`). An entry written again in a heading or a paragraph is a change of that
  entry, and looked at as one (`AskedLine.copiedIn`). When the model asks with nothing to choose from, the question is the code's.

A request in another language than its note writes no word of the line it changes, and every line would be in doubt.
Just before asking for want of any word, and never else, the model is asked two things (`LineDoubts`): which languages
the note and the request are in, and, when they are two, the request and its words for the thing in the note's. It is
not shown the note for the second, or it would copy a line. The same rule then judges by the words of both, a word of the
note's language only alike telling no line either. A line in doubt that writes the request's words only alike ("visit" for
"visita") is said in the note's language too, unless one may be a name. "La cita"
is "the appointment", which no line writes, and is asked; so is what follows a reply that cannot be read. The words for
the thing and the lines chosen are those the frame was built with: only the words are added to.

What each option stands for is kept with it (`Chosen`: the note's path, the line and its headings), so it is never
looked for again in the text. The choice goes on with the earlier request, and settles it whatever the names are. An
answer typed instead ("the second") that settles
nothing is not asked the same again: the loop is told what was offered, in order, and works with the answer (`TaskFrame.isAsked`). Whether what is typed is an answer at all, or a request of
its own to work on alone, the model says (`TurnRouter.answeredOf`). The question, its options, what they stand for and
its request are kept in the chat's history (`TurnAsked`), so it can be answered, and gone on with, when the chat is
opened again. For notes, the task's words are offered to the memory with the note chosen (`TaskFrame.rememberingOf`).

## 6. What the loop is held to

| Frame | What the loop does |
|---|---|
| One, settled | Work that only answers is not offered `ask_user` (`OfferedTools`), unless the note is the model's own pick or none was found. A change to another note it was shown (not one a new note is written from) is held once, and an answer from one while the note meant is unread has the loop read that note (`MustRead.concludedOf`), unless the note is the model's own pick (`FrameChoice`). The other notes of its name are neither shown nor read by the tools that look, but for one the task names too (`TaskFrame.namesakes`); the tools that change see the whole vault. A second new note is held once (`NewNoteCheck`) |
| Several | A shared name is read as each of them (`SharedNames`). When they are the notes a question's words fit, an answer with one of them unread is held once (`MustRead.fittingOf`) |
| Every | Never asked which. Before a change to them is proposed, the notes the model chose, and those beside them, are each read and looked at against the condition (`ConditionMembers`) |
| None | A second new note is held once (`NewNoteCheck`) |

The loop's prompt says the frame in one line (`TaskFrame.described`). A memory line that names a note the task does not
mean is not given (`TurnSetup.memoryOf`).

## Cost

One model call per turn, with no notes shown; one more when no name fits, with 14 candidates of about 1,000 tokens; one
short one when several fit and the memory names one of them; one
when the rest of the request names a note by its name; and one short one when a question back is
answered by typing.