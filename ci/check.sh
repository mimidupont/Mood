#!/usr/bin/env bash
# Repository checks for CI (T17). Run after `./gradlew assembleRelease` from the repo root; works in Git Bash too.
# Fails (exit 1) on: a permission or <queries> entry not on the allow-lists, INTERNET in any form, android.util.Log or
# println in app sources, use of Compose's LocalUriHandler, hard-coded colours outside Theme.kt (T46), more @Ignore than
# allowed. Warns on proofreading TODOs.
set -u
cd "$(dirname "$0")/.."
fail=0
err() { echo "::error::$*"; fail=1; }

# Only one test may be skipped: ReleaseConfigTest, until the founder's privacy URL and email land (T16b).
MAX_IGNORED=1

list() { grep -v '^#' "$1" | sed '/^[[:space:]]*$/d' | sort -u; }

manifest=app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml
if [ ! -f "$manifest" ]; then
  manifest=$(find app/build/intermediates -path '*release*' -name AndroidManifest.xml | head -n 1)
fi
if [ -z "$manifest" ] || [ ! -f "$manifest" ]; then
  err "No merged release manifest; run ./gradlew assembleRelease first"
else
  echo "Manifest: $manifest"
  if grep -q 'android.permission.INTERNET' "$manifest"; then err "The release manifest requests INTERNET (hard rule 1)"; fi
  actual=$(grep -oE '<uses-permission[^>]*android:name="[^"]+"' "$manifest" | sed -E 's/.*android:name="([^"]+)"/\1/' | sort -u)
  diff_out=$(diff <(list ci/allowed-permissions.txt) <(echo "$actual" | sed '/^$/d'))
  if [ -n "$diff_out" ]; then
    err "Permissions differ from ci/allowed-permissions.txt (< allowed only, > in manifest):"
    echo "$diff_out"
  else
    echo "Permissions: $(echo "$actual" | tr '\n' ' ')"
  fi
  queries=$(sed -n '/<queries>/,/<\/queries>/p' "$manifest" | grep -oE '(package|action)[^>]*android:name="[^"]+"' \
    | sed -E 's/.*android:name="([^"]+)"/\1/' | sort -u)
  qdiff=$(diff <(list ci/allowed-queries.txt) <(echo "$queries" | sed '/^$/d'))
  if [ -n "$qdiff" ]; then err "<queries> differ from ci/allowed-queries.txt:"; echo "$qdiff"; fi
fi

# No logging in the app: nothing about a user's mood may end up in logcat.
logs=$(grep -rnE 'import android\.util\.Log\b|(^|[^A-Za-z_.])Log\.(v|d|i|w|e|wtf)\(|(^|[^A-Za-z_.])println\(' app/src/main --include='*.kt' --include='*.java')
if [ -n "$logs" ]; then err "Logging in app sources (android.util.Log / println):"; echo "$logs"; fi

# LocalUriHandler throws when no browser is installed (T15); ExternalIntents.kt has the safe helpers.
uri=$(grep -rnE 'import androidx\.compose\.ui\.platform\.LocalUriHandler|LocalUriHandler\.current' app/src/main)
if [ -n "$uri" ]; then err "LocalUriHandler used; open links with ExternalIntents.kt instead:"; echo "$uri"; fi

# Theme (T46): screens take colours from Theme.kt's roles, so the dark theme cannot miss one. Files that keep fixed
# colours on purpose: the theme itself, the mood colours, the companion's drawing, the orb, Obloha and the shared month
# picture. Anywhere else a line needs "fixed colour" in a comment that says why.
COLOR_FILES='/(Theme|MoodBlend|Mascot|OrbPicker|SkyScreen|SkyModel|Recap)\.kt:'
colors=$(grep -rnE 'Color\.White|Color\(0x' app/src/main --include='*.kt' | grep -vE "$COLOR_FILES" | grep -v 'fixed colour')
if [ -n "$colors" ]; then err "Hard-coded colour outside Theme.kt; use a LocalNaladaColors role:"; echo "$colors"; fi

ignored=$(grep -rn '@Ignore' app/src/test --include='*.kt' | grep -v '^\s*//' | grep -c '@Ignore(')
if [ "$ignored" -gt "$MAX_IGNORED" ]; then
  err "$ignored ignored tests (at most $MAX_IGNORED):"; grep -rn '@Ignore(' app/src/test --include='*.kt'
fi

sk=$(grep -c 'TODO: SK proofread' app/src/main/res/values-sk/strings.xml)
en=$(grep -c 'TODO: EN proofread' app/src/main/res/values-en/strings.xml)
if [ "$sk" -gt 0 ]; then echo "::warning::$sk Slovak strings still marked TODO: SK proofread"; fi
if [ "$en" -gt 0 ]; then echo "::warning::$en English strings still marked TODO: EN proofread"; fi

if [ "$fail" -ne 0 ]; then echo "CI checks failed"; exit 1; fi
echo "CI checks passed"
