#!/usr/bin/env python3
"""chat-feedback.py [history.json ...]

The turns the person marked with a thumbs down in the app, each a case to look into (docs/dogfood-2026-12.md): the
request and the turn before it, what the chat looked at, what it said and proposed, and what they expected instead.
With no file, every vault's history in the app's data folder, as the app finds it on Linux, macOS and Windows. A file
it cannot read is left out with a line on stderr, as the app reads it as an empty chat. Reads only; prints Markdown.
"""
import glob
import json
import os
import sys

EXPECTED = {
    "NO_CHANGE": "nothing should have changed",
    "WRONG_NOTE": "the wrong note",
    "NOT_UNDERSTOOD": "it did not understand the request",
    "OTHER": "something else",
}


def data_folder():
    """The app's data folder (PlatformConventions.appDataDirectory)."""
    if sys.platform == "darwin":
        return os.path.expanduser("~/Library/Application Support/Notekea")
    if sys.platform.startswith("win"):
        return os.path.join(os.environ.get("APPDATA") or os.path.expanduser("~/AppData/Roaming"), "Notekea")
    base = os.environ.get("XDG_DATA_HOME") or os.path.expanduser("~/.local/share")
    return os.path.join(base, "notekea")


def files_of(args):
    if args:
        return args
    return sorted(glob.glob(os.path.join(data_folder(), "chat", "*.json")))


def turns_of(path):
    try:
        return json.load(open(path, encoding="utf-8")).get("turns", [])
    except (OSError, ValueError) as problem:
        print("Left out %s: %s" % (path, problem), file=sys.stderr)
        return []


def said_of(turn):
    """What the chat said: the text items of its turn, or the answer of a history written before them."""
    texts = [item["text"] for item in turn.get("items", []) if item.get("type") == "text" and item.get("text")]
    return " ".join(texts) or turn.get("answer", "")


def changes_of(item):
    return ", ".join(
        "%s %s" % (change.get("kind", "").lower(), change.get("title") or ", ".join(change.get("notes", [])))
        for change in item.get("changes", [])
    )


def lines_of(turn, before):
    lines = []
    if before:
        lines.append('- Before: "%s"' % before["question"].strip())
    lines.append("- Outcome: %s" % (turn.get("outcome") or "unknown").lower())
    for item in turn.get("items", []):
        if item.get("type") == "call":
            lines.append("- Call: %s %s" % (item.get("name", ""), item.get("target", "")[:120]))
        elif item.get("type") == "proposal":
            lines.append("- Proposed (%s): %s" % ((item.get("outcome") or "").lower(), changes_of(item)))
            if item.get("problem"):
                lines.append("- Problem: %s" % item["problem"])
    said = said_of(turn).replace("\n", " ").strip()
    if said:
        lines.append("- Said: %s" % said[:400])
    expected = turn.get("expected")
    lines.append("- Expected: %s" % (EXPECTED.get(expected, expected) if expected else "not said"))
    return lines


def main():
    good = bad = 0
    for path in files_of(sys.argv[1:]):
        turns = turns_of(path)
        for index, turn in enumerate(turns):
            feedback = turn.get("feedback")
            good += feedback == "good"
            if feedback != "bad":
                continue
            bad += 1
            print('## "%s"\n' % turn["question"].strip())
            print("\n".join(lines_of(turn, turns[index - 1] if index > 0 else None)))
            print("- History: %s, turn %d\n" % (os.path.basename(path), index + 1))
    print("%d marked bad, %d marked good." % (bad, good))


if __name__ == "__main__":
    main()
