#!/usr/bin/env bash
# Export a plain, runnable copy of the current working tree into code/<name>/.
# Excludes git/build/IDE noise. Used to produce the downloadable course snapshots.
#
#   tools/snapshot.sh ch-01-end
set -euo pipefail

[ $# -eq 1 ] || { echo "usage: tools/snapshot.sh <snapshot-name>"; exit 1; }
NAME="$1"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/code/$NAME"

rm -rf "$DEST"
mkdir -p "$DEST"

rsync -a \
  --exclude '.git' \
  --exclude '.gradle' \
  --exclude 'build' \
  --exclude '.idea' \
  --exclude '.kotlin' \
  --exclude 'code' \
  --exclude '.DS_Store' \
  "$ROOT/" "$DEST/"

echo "Snapshot written to code/$NAME"
