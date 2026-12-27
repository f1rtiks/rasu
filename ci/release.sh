#!/usr/bin/env bash
# Викладає dist/rasy-*.jar у реліз v<version>. Опис бере з розділу версії в CHANGELOG.md.
set -euo pipefail
version=$(sed -n "s/^version = '\(.*\)'$/\1/p" build.gradle)
jar="dist/rasy-1.21.1-$version.jar"
test -n "$version" && test -f "$jar"
awk -v h="## $version" '$0 == h { on = 1; next } /^## / { on = 0 } on' CHANGELOG.md > dist/notes.md
grep -q '[^[:space:]]' dist/notes.md || { echo "У CHANGELOG.md немає розділу «## $version»"; exit 1; }
tags=$(gh api "repos/$GH_REPO/releases?per_page=100" --paginate --jq '.[].tag_name')
if grep -qxF "v$version" <<< "$tags"; then echo "Реліз v$version уже є"; exit 0; fi
zip -j "dist/rasy-$version-mod.zip" "$jar"
gh release create "v$version" "$jar" "dist/rasy-$version-mod.zip" \
  --target "$GITHUB_SHA" --title "Раси: Еволюція $version" --notes-file dist/notes.md
