#!/usr/bin/env bash
# Turns a clean Firefox checkout into YoloFox: patches first, then new files on top.
# Usage: tools/apply.sh <firefox checkout>
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
src="$(cd "$1" && pwd)"
for p in "$root"/patches/*.patch; do
  [ -e "$p" ] || continue
  echo "patch: $(basename "$p")"
  git -C "$src" apply --whitespace=nowarn "$p"
done
if [ -d "$root/overlay" ]; then cp -R "$root/overlay/." "$src/"; fi
