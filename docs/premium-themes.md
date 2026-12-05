# Premium color themes (PR E) — design notes

PR E replaces the ten color themes beside Workspace Blue with six crafted ones, each in light and dark
(`docs/loop-frame-plan.md`, "Where it ends", 2026-12-04). This file holds the design step: the candidates, how they
were checked, what the developer picked and how it was built.

## How the candidates were made

- **Feeling, not copies.** Each theme takes the mood of a reference app and none of its colors, names or branding.
- **The same roles as Workspace Blue.** Every candidate fills the roles `WorkspaceBlueSchemes` fills (page, note
  surface, sidebar, tab chrome, raised parts, ink, muted text, primary and the text on it, selection and the text on
  it, two outlines, the tag accent), so each theme can be one `<Name>Palette.kt` beside `WorkspaceBluePalette.kt`. The
  error colors stay Workspace Blue's.
- **Contrast.** Ink, muted text, primary, accent and error reach WCAG AA (4.5:1) on page, surface, sidebar, chrome,
  raised parts and selection, and the text on primary and on selection does too, in both modes of all six themes.
- **Rendered on the real screens:** the vault tree, two tabs, the Arepas note in the editor and the chat panel with
  an answer and its sources, headless, from a temporary test that was deleted afterwards.

## The candidates

| Theme | Feeling (reference) | Light | Dark | Primary |
|---|---|---|---|---|
| Paper | Warm paper and soft ink for long writing (Bear) | Warm off-white | Warm charcoal | Coral red |
| Graphite | Neutral, precise, technical (Linear) | Cool near-white | Near-black graphite | Cool violet, teal tags |
| Sky | Clean white, lots of air (Things) | White, blue-grey sidebar | Blue-tinted charcoal | Sky blue, amber tags |
| Canvas | Layered surfaces, documental (Craft) | White note on a grey canvas | Lifted note on ink | Indigo, magenta tags |
| Sepia | Cream and ink brown, night reading (iA Writer, Kindle) | Cream | Brown-black, cream ink | Rust brown, olive tags |
| Forest | Deep moss and cream, natural and quiet (Bear, Ulysses) | Cream with green sidebar | Moss-black | Moss green, bark tags |

### Palettes

#### Paper

| Role | Light | Dark |
|---|---|---|
| page | `#F6F3EC` | `#1F1D1B` |
| surface | `#FCFAF5` | `#262422` |
| sidebar | `#EFEAE1` | `#1C1A19` |
| chrome | `#F3EFE7` | `#222020` |
| raised | `#EAE5DB` | `#312E2B` |
| ink | `#2E2A26` | `#E8E2D9` |
| muted | `#5E574F` | `#A9A196` |
| primary | `#B33A31` | `#F07B6F` |
| onPrimary | `#FFFFFF` | `#1F1D1B` |
| selection | `#F9E3DE` | `#3E2724` |
| onSelection | `#9C3229` | `#F4B3AB` |
| outline | `#DCD5C9` | `#403B37` |
| outlineVariant | `#E8E2D8` | `#2F2C29` |
| accent | `#805610` | `#DDA75C` |

#### Graphite

| Role | Light | Dark |
|---|---|---|
| page | `#F7F7F8` | `#111113` |
| surface | `#FDFDFD` | `#17171A` |
| sidebar | `#F0F0F2` | `#0F0F11` |
| chrome | `#F4F4F6` | `#141417` |
| raised | `#EAEAEE` | `#202025` |
| ink | `#1B1C20` | `#E4E5E9` |
| muted | `#5A5C65` | `#9C9EA7` |
| primary | `#5753D6` | `#9592F6` |
| onPrimary | `#FFFFFF` | `#111113` |
| selection | `#ECEBFB` | `#26254A` |
| onSelection | `#3F3BB3` | `#CBC9FF` |
| outline | `#DBDBE1` | `#2D2D34` |
| outlineVariant | `#E7E7EB` | `#1F1F24` |
| accent | `#0A6F75` | `#5CC9C2` |

#### Sky

| Role | Light | Dark |
|---|---|---|
| page | `#F5F7FA` | `#1A1D21` |
| surface | `#FFFFFF` | `#202328` |
| sidebar | `#F0F3F7` | `#17191D` |
| chrome | `#F7F9FB` | `#1C1F23` |
| raised | `#EBEFF4` | `#2A2E34` |
| ink | `#1E2832` | `#E4E8EE` |
| muted | `#505E6B` | `#9BA5B0` |
| primary | `#1265C0` | `#5DB0F6` |
| onPrimary | `#FFFFFF` | `#0E1924` |
| selection | `#E2EFFD` | `#1B334A` |
| onSelection | `#0D58A8` | `#BBDDFC` |
| outline | `#DAE1E9` | `#363B43` |
| outlineVariant | `#E9EEF3` | `#2A2E34` |
| accent | `#9A4F00` | `#F2B84B` |

#### Canvas

| Role | Light | Dark |
|---|---|---|
| page | `#ECEEF3` | `#131419` |
| surface | `#FFFFFF` | `#1D1F28` |
| sidebar | `#E6E8EE` | `#101116` |
| chrome | `#EDEFF3` | `#16171D` |
| raised | `#F3F4F8` | `#272938` |
| ink | `#1D1F2E` | `#E4E5EF` |
| muted | `#52566F` | `#9DA0B6` |
| primary | `#4B46D2` | `#8E8AF8` |
| onPrimary | `#FFFFFF` | `#131419` |
| selection | `#E6E5FB` | `#2B2A52` |
| onSelection | `#3A35AD` | `#CFCDFF` |
| outline | `#D4D7E1` | `#34364B` |
| outlineVariant | `#E3E5EC` | `#262837` |
| accent | `#B0306C` | `#F28AB8` |

#### Sepia

| Role | Light | Dark |
|---|---|---|
| page | `#F2E9D7` | `#1D1914` |
| surface | `#F8F1E3` | `#241F19` |
| sidebar | `#ECE2CE` | `#191511` |
| chrome | `#F0E7D4` | `#201B16` |
| raised | `#E7DCC5` | `#2F2820` |
| ink | `#3A2E24` | `#E4D6BF` |
| muted | `#66553F` | `#A99B85` |
| primary | `#8E4F22` | `#D79D62` |
| onPrimary | `#FFFFFF` | `#1D1914` |
| selection | `#EAD7B9` | `#3B2F22` |
| onSelection | `#703A15` | `#EDC99E` |
| outline | `#D7C9AE` | `#3E352B` |
| outlineVariant | `#E5D9C2` | `#2E271F` |
| accent | `#52601B` | `#BCC37E` |

#### Forest

| Role | Light | Dark |
|---|---|---|
| page | `#F3F2EA` | `#141A15` |
| surface | `#FBFAF5` | `#1A211B` |
| sidebar | `#E8EADF` | `#121713` |
| chrome | `#EEEFE6` | `#161C17` |
| raised | `#E5E7DB` | `#243026` |
| ink | `#233023` | `#DDE3D4` |
| muted | `#535E4D` | `#9BA693` |
| primary | `#2D6843` | `#82C192` |
| onPrimary | `#FFFFFF` | `#121713` |
| selection | `#DCEADC` | `#223B2A` |
| onSelection | `#21522F` | `#B8DEC1` |
| outline | `#D4D8C7` | `#2F3B31` |
| outlineVariant | `#E3E6D9` | `#222B24` |
| accent | `#925625` | `#DBA268` |

## The developer's picks (2026-12-04)

All six approved as rendered: "Me gustan todos aprobados reemplaza los viejos por esos". They replace Polar, Desert,
Storm, Ocean, Lavender and the old Forest with exactly the palettes above.

## How they were built

- `ThemeColors` gained the two roles the old palettes borrowed from others: `onSelection` (the text on the selection,
  before the ink) and `divider` (the light outline, before the raised color). The tag accent takes the text of the
  lead color.
- `ColorTheme.fromId` gives Workspace Blue for every id that is gone, the old themes' and the earlier retired ones'
  alike: the new themes are not close to any old one. Forest keeps its name and its id `forest`, so whoever had the old
  Forest gets the new one.
- The system's accent (macOS redesign 4B) is moved toward the ink in up to 24 steps, not 12: macOS's yellow on
  Sepia's cream sidebar needed more than 12 to reach AA. A readable accent stops at the same step as before.
- `ColorThemeSchemesTest` checks every pair the app draws, for the six themes in both modes.

## The design rounds on the same PR (2026-12-04 and 2026-12-05)

The developer asked for all design work to go on this branch. Each change was picked from rendered options.

- **Tree (1A):** folder icons are neutral; the accent marks only the folders that hold the selected note.
- **Welcome (2A):** the actions are stacked; with no recent vaults a quiet features list and a sample note show. The
  Open folder… button is as tall as a control (32 dp), the screen's one primary action.
- **Reading type (3A):** Noto Serif (bundled, OFL) for the note's text slots; `displayLarge`, the serif at 22, for a
  page's title.
- **Note header (4B):** the toolbar is the editor list's first, sticky item, with the folder path; properties have no
  card. A first block that is only `# <note name>` is hidden off-cursor.
- **Settings (C):** each section's title in the serif on the left, the ✕ in the muted gray of every icon button on the
  title's row (it was red, the one red icon), the chosen section on a faint wash with its icon in the accent (no bar, the developer's review), and every
  group of more than one setting named. The AI model section uses the same page as the others.
- **Tasks (A):** one sheet: a group is a heading (note, folder, "1 of 2 done") and its tasks, hairlines between
  groups, no cards and no progress bar.
- **Brand accent (A, then the brand's blue):** a line on the open tab of the active pane, first in the theme's tertiary, then
  in its primary (the developer: the amber read as a warning);
  and the unsaved dot.
- **Side panel:** floating over the note in a narrow window, it has a hairline on its inner edge besides its shadow.
- **Status bar:** no line endings or encoding; the cursor's place stays, as the chat cites notes by file and line.
- **Files:** the tree's "Files" header shows only under bookmarks, the one place it tells two lists apart.
- **Names and the default (2026-12-05):** Workspace Blue is renamed Harbor (Puerto), a name like the others; its id
  stays `workspace_blue`, so whoever chose it keeps it. Sky is the default, first of the cards; a theme that is gone
  gives Sky. The chat names themes by their names (`ColorTheme.named`), never their ids.
- **Selectors (A, then B):** first underlined in the accent; then, at the developer's review, back on a track with the
  chosen tab on the selection's blue wash (`primaryContainer` / `onPrimaryContainer`, AA in every theme). The accent never
  colors text: Harbor's orange is 2.9–3.3 on its light surfaces, under AA. The open tab in the tabs' menu (A) sits on
  a wash of the accent, with its icon, in one line.

Left for later on purpose: the Study tab (its own PR), the tabs shrinking evenly when they do not fit, the folder
counts shown on hover only, and the word count shown both under the title and in the status bar.

## Fixed after the review of 2026-12-05

A review of the two small model features the developer asked about found these, fixed the same day:

- **Ask about Settings:** closing Settings stops the reply and drops the spotlight (`OnClose`), so a reopened dialog no
  longer jumps to the last setting asked about; a reply's words show a setting only in the section open (common
  words, "claro" or "recuerda", jumped to Appearance or Chat memory); any failure, not only the model's, shows under
  the question; the guide now has Sync's automatic sync and interval, the system's accent and the models' sizes.
- **Query, Describe what you want:** any failure ends the filling with a notice (it stayed on "Filling the rules…");
  Stop cancels it; with no model it says where to get one; a wrong folder is told as a folder, and "Did you mean" is
  left out when nothing is close.

## Last round (2026-12-05, evening)

- **Focus ring:** drawn only while the keyboard moves the focus (`FocusVisibility`, as :focus-visible), followed on the
  window's root, dialogs and menus; a click no longer leaves a ring on a sidebar row, a rail button or a tab.
- **Connections:** the matches in a passage are bold in the brand's blue (option C), with no wash; folder icons and
  chips are neutral everywhere but the graph, whose legend gives its colors a meaning (`NoteLooks` lost its colors).
- **YouTube:** a card's click opens the video in the system's browser on every system. The embedded players
  (WKWebView, WebKitGTK in a GtkPlug, WebView2) and the window of their own were removed with webview-kmp, since
  none was reliable on all three systems.
- **The PR's review:** the hidden title is a derived state, read per item, not per key; every chosen segment keeps its
  keyboard ring; the title bar on Windows follows the theme's dark mode.

## Open

Nothing is left open in this PR.
