# Suggestions and tips — design

Asked for by the developer on 2026-12-04: an agent that suggests things the person truly values about their notes,
never a Clippy, and tips that teach, over time, what Notekea can do. To be built in its own pull request (PR C of
`docs/history.md`, "Loop-frame plan", "Where it ends"), after the mockups are picked.

## Why Clippy was hated, and the rules that follow

Clippy interrupted, guessed the person's intent wrong, said the obvious, forgot every "no" and offered nothing to
act on. So:

1. **It never interrupts.** No pop-up, nothing over the note being written. Suggestions wait in their own tab.
2. **It speaks of the person's own notes**, each suggestion naming the note and line it comes from; never general
   advice about writing.
3. **One click settles it:** an action, Not now, and ✕ with "Don't suggest this again", remembered for good.
4. **Silence over a wrong guess:** few suggestions a week, only those the code is sure of.
5. **The code finds, the model at most words it.** The first version uses no model at all.
6. **Measured:** a kind of suggestion accepted under 30 % of the time is removed.
7. **Local only:** nothing goes to the web or to the model unless the person asks.

## Where it lives

- An icon on the left rail, beside Tasks and Study, that opens the Suggestions tab. **On by default** (the
  developer's decision): a person who does not want it does not open it.
- A quiet dot on the icon, never a number, and only for something new about the notes; tips never light it.
- Nothing opens by itself.
- Settings → Suggestions: each kind on or off, the tips hidden, "Show the tips again".

## The tab

Two sections, the useful one first:

- **For your notes:** a card a suggestion, with what was found, where (note and line) and its buttons.
- **Get to know Notekea:** one tip at a time, never a list, the section folded on request, its progress quiet in
  its title ("3 of 20"), with no badges or streaks.
- Empty: "All caught up", with no guilt.

## Suggestions, first version (code only, no model)

| Kind | What the code finds | Action |
|---|---|---|
| Tasks left behind | open tasks in last week's daily notes | Move to today |
| Dates coming | a date written in a note ("the contract ends 31/10/2027"), 30 days before | Open the note |
| Broken links | `[[Note]]` or `[text](Note.md)` to a note that does not exist | Create the note |
| Duplicates | two notes almost the same ("Arepas", "Arepas (Copy 1)") | Compare them |

Later, with the model and their own measurement (PR D): facts that contradict each other between notes, mentions
that could be links, notes left at the vault's root given a folder, notes with facts and no study cards.

## Tips

1. **Only what the person has not used.** A tip about cards never shows to someone who made cards.
2. **Learnt by use:** using the feature, through the tip or not, marks it learnt and the tip goes.
3. **From the basics up:** creating and linking first, then the chat and the web, sync and templates last.
4. **At most one new tip a day**; one dismissed never comes back.
5. **Try does the thing:** it opens the chat with the request written, or the feature itself; never a help page.
6. **Where the onboarding ends:** the three-step onboarding (5.1) is not repeated.

The first catalog, of what Notekea already does:

| Level | Tips |
|---|---|
| Start | Make a note with the chat · Link notes with `[[` · Find a note fast · A first task with a box |
| Organize | Templates · Bookmarks · Properties · Tags · A note embedded in another |
| The chat | Ask your notes · Change a line with a sentence · "Remember that…" · Your country in Settings |
| The web | Search the web from the chat · Keep a page as a note · Trusted sources |
| Study | Make cards from a note · Study by folder · Write a card by hand |
| More | Videos in notes · Color themes · Sync with Git · Your notes work in Obsidian |

Tips by context, in the tab only: a link pasted → "Keep this page as a note"; a note full of facts → "Make cards of
this note"; the same structure written three times → "Make it a template".

## To decide with the mockups

Rendered with the macOS design guidelines skill, for the developer to pick before the final UI: the rail icon and
its dot; the card of a suggestion and of a tip; the tab's two sections; whether the open note's suggestions also
show in the side panel. Strings in English and Spanish from the first day.

## What was built (PR C, 2026-12-05)

The design picked was A: a card for each suggestion and a quiet tip under it. Built as described above, with these
choices:

- The suggestions live in their own feature (`suggestions`); their kinds and the person's preferences in
  `core/suggestions`, so Settings shows them. Each vault's marks (dismissed, a week's wait, seen for the dot) are kept
  apart.
- Daily notes' names moved to `core` (`DailyNotes`) and today's note is a port (`TodayNote`), so Move to today needs
  no other feature.
- A date is only one written `2027-10-31`, or `31/10/2027` when the day or month can only be one of them; a task's
  date (the Tasks tab has it), one in code, and a daily note's are left out. A link to a heading, a file that is no
  note, or a day's daily note is not called broken.
- A copy is a note named as another with more after it, nine in ten of its lines alike.
- Tips are learnt from the app's trail of steps (`IntentTrail.steps`); a chat action of any kind counts as one, as
  the trail does not tell them apart.
- Try it opens the place, never the step that teaches the tip: the person takes that step, and only then is the tip
  learnt. So the tips whose step is the opening itself (a link, a bookmark, a card by hand) have no Try it.
- A day change looks again and may bring the next tip. Hidden, the tab looks 30 s after the notes change, only for
  its dot; shown, after 800 ms.
- Not done yet: removing a kind accepted under 30 % of the time needs counts nobody keeps yet; it waits for the
  dogfooding. Settings › Appearance and Chat memory cannot be opened at their section from a tip, so the themes tip
  has no Try it.

## PR D: the kinds with the model, measured (2026-12-06)

Each kind was measured on the nine dev vaults before it was kept; a wrong suggestion is worse than none, so a kind
says something only where it was measured right four times in five. The measures run by hand (they read the vaults
as committed, with git): `MentionSuggestionEvalRealModelTest` (`:app:modelTest`), `FolderChoiceEvalChatModelTest`
and `FactCheckEvalChatModelTest` (`:app:chatModelTest`).

| Kind | How | Measured | Kept |
|---|---|---|---|
| Names written without a link | Code: a name of two words, or one with its capital inside a sentence, written as plain words where the note does not link it | The vaults' 599 wiki links written back as words: 89 % found again, at least 83 % of what it says is such a link | Yes |
| Notes with no cards | Code: a note long enough to study, in a folder where two notes and half of them have cards | A rule, no guess | Yes |
| Notes given a folder | By meaning (the closest notes' folders): 58 % right. The model choosing among the folders, each shown by its notes' names: E4B 77 %, E2B 64 %; asked twice, the folders listed both ways, kept when both agree: E4B 84 % right for 74 % of the notes, E2B 75 % | E4B and larger |
| Facts told differently | Code: a line that links a note, holds a number and shares two words with the note's own lines that hold numbers; the model reads those lines only and answers yes or no | Real lines said to contradict: E4B 1 of 42 (2 %), E2B 3 of 42; a number changed in them told: 47 % (a floor, as the check counts a number written elsewhere in the lines) | E4B and larger |

- The model is asked only when the person asks (rule 7): Look deeper with the model, under the cards, while it has
  something to ask; one question at a time, apart from the looks so the code's cards never wait for it, and a note
  or line again only when it changed. A model past the small one is needed; the small one is never asked, as
  measured. An answer it could not give is not kept.
- Mentions and the move of a note to its folder use what the app already does: `LinkMentionUseCase` (moved from the
  connections to `core`, so both use it) and the tree's move, which updates the links.

