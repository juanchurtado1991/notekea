#!/usr/bin/env bash
# Writes the notes of a release: its section of CHANGELOG.md, then its installers and how to open them.
#
# Usage: release-notes.sh <tag, as v1.0.0> <address of the repository>
set -euo pipefail

readonly tag="$1" repository="$2"
readonly version="${tag#v}"
readonly changelog="$(dirname "$0")/../../CHANGELOG.md"

section="$(awk -v heading="## [$version]" '
  index($0, "## ") == 1 { inside = (index($0, heading) == 1); next }
  inside { print }
' "$changelog")"

if [ -z "${section//[[:space:]]/}" ]; then
  echo "CHANGELOG.md has no section \"## [$version]\"" >&2
  exit 1
fi

cat <<EOF
$section

## Download

| System | Installer |
|---|---|
| Windows | \`Notekea-$version.msi\` |
| macOS, with Apple silicon | \`Notekea-$version.dmg\` |
| Linux (Ubuntu or Pop!_OS 22.04, Debian 12, or later) | \`notekea_${version}_amd64.deb\` |

On Linux, the chat uses the graphics card from Ubuntu and Pop!_OS 24.04 and Debian 13 on. On older ones it runs on the
processor, and is slow.

The installers are not signed, so the first time your system asks you to confirm that you want to open Notekea:
[First launch]($repository/blob/$tag/README.md#first-launch) shows what to click. \`SHA256SUMS.txt\` holds each
installer's checksum.
EOF
