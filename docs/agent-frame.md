# The task's frame

The first step of every turn of the loop that works on notes, built on 2026-11-17 to replace the loop's word-list
checks. Decided with the developer the same day: foundations, not patches (`AGENTS.md`).

## Why

The loop scored about 88 % on the 259 tasks it was tuned on, but 62 % (4B) and 74 % (9B) on a vault written blind
(`docs/eval.md`, "Fresh vault"). Much of the gap came from checks that read the task's words with lists and regular
expressions: `AmbiguousTask`, `SingularTask`, `ToldApart`, `SharedNames`, `MemoryChoice` and an unread-notes check, all
gone since but `SharedNames`.

- Each check was written against a failure the developer had seen ("the budget", "Laura's phone", "both of my Goals
  2027 notes").
- On new phrasings they asked when the task was clear, and did not ask when it named one entry of several ("change
  the appointment to 11:00").

## How it works

1. **The code finds the candidates** (`FrameCandidates`, `TurnFrames`). These are:
   - the notes the memory links for the task's words;
   - the open note;
   - the notes the chat's last answer wrote, changed or cited (`TurnNotes`, `TurnSetup.nearOf`): "now format that
     note" right after a recipe was written means the recipe (dogfood 2026-12-07). The open note and these are
     marked `(talked about)` to the frame's model, which is told once what the mark means; with none, the list
     reads as before. When the task's words name no note ("that note"), the model is first asked to pick among the
     notes talked about alone, and may say none of them (`TaskFramer`);
   - the notes whose name or folder shares a word with the task;
   - the notes the hybrid search finds for it;
   - every note sharing a name with one of those.

   That is at most 14 notes. Inside each note, the entries the task's words touch are shown too: list items, tasks
   and table rows, by a word of their own or by the heading of their section. Words are matched by their stem (four
   letters or more, or three with a capital for names). No word list says what the task means.
2. **The code and the model settle what the task means** (`TaskFramer`, `FrameQuestions`, `FrameGroups`), changed
   on 2026-11-18 by step 2.2 of `docs/history.md`, "Plan to the blind targets":
   - **How many?** Asked of the model from the task's words and the memory alone, with no notes shown: one,
     several, every or none; the task's own words for the thing; and whether the thing is an item inside a note
     (an appointment, an order) or a whole note.
   - **Which note, for one thing?** A set is the candidates whose names share a word of the task's words for the
     thing (two Budget 2026, two Lauras). The code settles it first, in this order: a word or a number of one
     note's path the task writes ("the work budget", "ADR-015"); a line of the memory that names one of them
     ("Laura" is [[Laura Castro]]); a word of the task that only one of their notes writes ("Tomás from the chess
     club"). When none of their notes writes a word of its own, the set stays open: nothing tells them apart. Only
     when several do is the model asked, and it marks each of those yes or no under a grammar that requires every
     id; the code counts. With no set, the model picks the one candidate the task is about, or none.
   - **Which entry, for a change to an item?** The entries of the note meant, those the task's words touch or every
     one when fewer than two are, are marked yes or no, and the code counts: one, that entry; several, open between
     them; none, the whole note. A question's entries are not marked: it often adds them up.
   - **Which ones, for several?** The model lists the notes the task names.

   A reply that cannot be read is no frame. What was measured, on the frame alone (`FrameEvalChatModelTest`):

   | Design | Development exams, misses of 74 / false alarms of 319 (4B) |
   |---|---|
   | One question "which?", with "not said" offered (the model always picked one, or left a whole set open) | 37 / 52 |
   | The model marks every note and entry; folder sets removed | 43 / 25 |
   | The code tells namesakes apart by their own words; only changes mark entries | 36 / 15 |

   The first design of all asked everything in one call: the 4B said "several" for "Laura Castro's email" and
   listed every note it saw, and the tuned tasks that ask back fell from 24 of 24 to 10.
3. **The code holds the turn to it** (`TaskFrame`). What it does depends on what the frame says:

   | Frame | What the loop does |
   |---|---|
   | Open: one meant, several fit | An end that does not ask is held, and the next call may only ask, with the frame's options (`UnsettledEnd`) |
   | Settled: one meant, one fits | A question is held once (`NeedlessEnd`). A change to another note it was shown is held once, and so is an answer from another note while the one meant is unread (`FrameChoice`); never when the note meant is the model's own pick, which neither the words, the memory nor its marks settled (`TaskFrame.isGuessed`), which the prompt still names. A second new note under another title is held once, the first named (`NewNoteCheck`) |
   | Several | An answer with one of them unread is held, and the loop reads them (`MustRead.severalOf`). A shared name is read as each of them (`SharedNames`, `ChangeTool`) |
   | Every | Never asked which |
   | None | A second new note under another title is held once, the first named (`NewNoteCheck`), as for one |
   | No frame | Nothing is held back for it |

   **Only rivals are left open** (`FrameGroups.rivalsOf`, 2026-11-25): the notes left open are those of one folder or
   one name, two things of one kind. A meeting with Marco and the note on Marco, or an experiment and a paper about
   its method, share a word and are no choice: the model picks the one the task is about, as with no set. On dev and
   three samples of the pool, every set this closes had been asked wrongly, on both models.

   **A question is not asked back** (`NeedlessEnd`, 2026-11-25): when the task is a question and the frame leaves
   nothing open, a question the model asks on its own is held every time, and `ask_user` is no longer offered. It
   answers with what it found, and says what the notes do not hold. Asked back so, the E4B was right 0 times of 33.

   **The last look** (`OtherTargets`, 2026-11-25): the frame judges before anything is read; when a change to one
   thing is proposed, its note and its line are known. The code finds what else the request could be about: the notes
   whose names write the same words of it, the entries of the changed line's section and kind (`NoteEntries`), and
   those of another note that write more of the request than the line does (`RequestCover`). An entry lacking a name
   or a number the line shares with the request is another thing. The model marks each, as in the frame, and several
   marked hold the change, once, for the person to choose. Not looked at: the open note, one the memory names, and a
   change the frame says is to several.

   **The look at a condition's notes** (`ConditionMembers`, 2026-12-04): when the frame says every note a condition
   picks out ("tag the clients who owe") and the proposal changes whole notes (a tag, a property), the model chose the
   notes in one go. Before it is proposed, each note it chose and each beside them in their folders (24 at most) is
   read alone, and the model says whether it meets the request; the code compares. A choice they do not agree with is
   held once, the model told which notes meet it and which do not. On the E4B's blind pool (seed 12), such tags were
   the largest group of wrong changes: 7 of 28, notes that met the request left out or others tagged. An answer about
   every such note gets the same look (2026-12-12): the unread notes of each folder where two or more were read (one
   read note may be the context; two of a kind make the folder the condition's place), 24 at most, are marked one by
   one, by the frame's words for the notes rather than the question, and those that meet them are named once, to be
   read before the answer. "The decisions of the October meetings" was answered from the meetings whose text says
   "decisions", the Budget meeting unread.

   The loop's prompt says the frame in one line. A memory line naming a note the frame says the task does not mean
   is not given (`TurnSetup.memoryOf`). The words of an open question become the memory's line once the person
   picks one (`TaskFrame.rememberingOf`).

## What it removed

These checks are gone, with the tests that described their word lists: `AmbiguousTask`, `ToldApart`,
`SingularTask`, `MemoryChoice`, `TurnSetup.apartOf` and `settledOf`. The loop's prompt also lost its rules about
"the" and "it".

The checks that are about the loop's own calls, not the task's words, stay: `UnreadChoice` and `SharedNames`'
message. `SameNoteQuestion` and the one-option question were removed on 2026-12-01: they changed no turn of the 12B
on seeds 10–14 nor of the E4B on seed 12, and held back no call in any web task of the three models.

`RouteWords`, which corrected the router's kind of work by words, is gone (the code review of 2026-12-01): the
router's choice stands, and the router itself says whether a request asks for the web (`TurnRoute.isWeb`).

## Cost

The frame is one more model call per turn, of at most 160 tokens of reply. The prompt is about 1,000 tokens with 14
candidates.
