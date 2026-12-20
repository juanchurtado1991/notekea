# Editor code history notes

The stories behind rules in the editor's code (`app/src/commonMain/kotlin/app/notekea/editor/`), moved out of its
comments so they say only what the code does and why (`GUIDELINES.md` §6: the history goes to `docs/`). Grouped by
file, paths relative to the editor package; each line keeps the request, review or date that led to the rule.

## data/DesktopFilePosters.kt

- The code review of 2026-11-13: each keystroke threw the poster away as it was ready and started FFmpeg again.

## data/FfmpegVideoCompressor.kt

- Failed or cancelled copies deleted: the bug hunt of 2026-11-11.

## data/VideoPoster.kt

- A video's poster never black when it has another frame: the developer's request of 2026-11-13.

## domain/FilePosters.kt

- A PDF's and a video's card shows a small picture of the file: the developer's request of 2026-11-13.

## domain/TableText.kt

- The code review of 2026-11-22: lines were also cut at `\r`, so a row after `\r\n` started one early.

## domain/VideoCompressor.kt

- Videos over GitHub's 100 MB are made smaller before they are attached: issue #141.

## domain/YouTubeDetails.kt

- A pasted YouTube link becomes a card with the video's title and picture: issue #141.

## presentation/attachments/EditorAttachments.kt

- Bug hunt of 2026-11-11: the YouTube pictures were kept for the whole session; now only the note shown keeps them.

## presentation/properties/AddPropertySections.kt

- The sections of "Add property": design C of 2026-12-18.

## presentation/properties/PropertiesView.kt, PropertyChips.kt

- The properties as one line of chips under the title: design A, chosen 2026-12-18.

## presentation/properties/StatusValue.kt

- The status as a pill in its color: design 2B, chosen 2026-12-14.

## presentation/viewmodel/EditorFiles.kt, EditorVideos.kt

- A YouTube address pasted alone becomes its card, and a video over 100 MB is compressed first: issue #141.

## presentation/viewmodel/EditorViewModel.kt

- The code review of 2026-11-22: a note that failed to open kept the text of the note before it, still editable; the
  buffer is now emptied before the note is read.

## shell/presentation/workspace/sidepanel/SidePanel.kt (moved out of the editor in the review of 2026-12-20)

- The side panel holds only the chat since 2026-12-18: the outline moved to the page's edge, the connections to the
  note's foot and Note info under its title.
