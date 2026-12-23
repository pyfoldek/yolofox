#!/usr/bin/env bash
# Saves the edits made in upstream/ as patches/ (changed files) and overlay/ (new files).
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root/upstream"
rm -rf "$root/overlay" "$root/patches"; mkdir -p "$root/overlay" "$root/patches"
git -c core.quotepath=off diff --binary --full-index > "$root/patches/0001-yolofox.patch"
git -c core.quotepath=off ls-files -z --others --exclude-standard | while IFS= read -r -d '' f; do
  mkdir -p "$root/overlay/$(dirname "$f")"; cp "$f" "$root/overlay/$f"
done
echo "changed: $(git diff --name-only | wc -l), new: $(find "$root/overlay" -type f | wc -l)"
