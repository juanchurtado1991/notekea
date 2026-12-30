#!/usr/bin/env bash
# What a person has before an upgrade, and whether it is all there after it: a vault with two notes, the last one opened,
# and a setting of their own. The nightly writes it, starts an old version and then the new one, and checks it.
#
# Usage: upgrade-data.sh write|check <Notekea's data folder>
set -euo pipefail

readonly settings="$2/settings.properties"
readonly vault="$HOME/Upgrade notes"
readonly kept="$HOME/upgrade-notes-as-written"
# The tree's order, in m1-rc1 as now; a new install has the other order.
readonly own_setting="tree.sort=MODIFIED"

write_data() {
  mkdir -p "$(dirname "$settings")" "$vault/Journal"
  printf -- '---\ntags: [plan]\n---\n# Plan\n\nSee [[Monday]].\n\n- [ ] Buy bread\n' > "$vault/Plan.md"
  printf '# Monday\n\nCafé con Ana, 10:30.\n' > "$vault/Journal/Monday.md"
  cp -R "$vault" "$kept"

  local path="$vault"
  # Windows' own path, its backslashes doubled as a properties file writes them.
  if command -v cygpath > /dev/null; then path="$(cygpath -w "$vault" | sed 's/\\/\\\\/g')"; fi

  printf '%s\n' "vaults.recent.count=1" "vaults.recent.0.path=$path" "vaults.recent.0.openedAt=1" "$own_setting" \
    > "$settings"
}

check_data() {
  local note setting

  for note in Plan.md Journal/Monday.md; do cmp "$kept/$note" "$vault/$note"; done

  # Java writes Windows' line ends there.
  for setting in "$own_setting" "vaults.recent.count=1"; do
    tr -d '\r' < "$settings" | grep -x "$setting" || { echo "Lost: $setting"; exit 1; }
  done

  echo "The notes and the settings are as they were."
}

case "$1" in
  write) write_data ;;
  check) check_data ;;
  *) echo "write or check, not $1" >&2; exit 2 ;;
esac
