#!/usr/bin/env bash
# Downloads the reference verb database used by ReferenceAgreementTest into
# src/test/resources/reference/jehle/ (git-ignored, for local use only).
#
# Source: Fred Jehle's Conjugated Spanish Verb Database, JSON version by miko3k/verbos,
# licensed CC BY-NC-SA 3.0 (http://creativecommons.org/licenses/by-nc-sa/3.0/).
# For personal, non-commercial use only; never commit the downloaded files.
# See docs/third-party-material.md.
set -euo pipefail

COMMIT=3cdaa39b0e410c3597446523860121c75ab1cb58
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TARGET="$ROOT/src/test/resources/reference/jehle"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

git clone --quiet https://github.com/miko3k/verbos.git "$TMP/verbos"
git -C "$TMP/verbos" checkout --quiet "$COMMIT"

mkdir -p "$TARGET"
cp "$TMP/verbos/verbs/"*.json "$TARGET/"
cp "$TMP/verbos/license.txt" "$TARGET/LICENSE.txt"
echo "Reference data ($(ls "$TARGET"/*.json | wc -l) verbs) copied to $TARGET"
