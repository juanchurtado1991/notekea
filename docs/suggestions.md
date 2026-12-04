# Suggestions and tips — design

Asked for by the developer on 2026-12-04: an agent that suggests things the person truly values about their notes,
never a Clippy, and tips that teach, over time, what Notekea can do. To be built in its own pull request (PR C of
`docs/loop-frame-plan.md`, "Where it ends"), after the mockups are picked.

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
| Broken links | `[[Note]]` to a note that does not exist | Create the note |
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
