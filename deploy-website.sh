#!/bin/sh
# Publishes the website/ folder to the gh-pages branch (GitHub Pages serves it at https://pvhkr7.github.io/Vital/).
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
TMP="$(mktemp -d)"
rsync -a --exclude='._*' --exclude='netlify.toml' "$ROOT/website/" "$TMP/"
touch "$TMP/.nojekyll"
cd "$TMP"
git init -q -b gh-pages
git add -A
git commit -q -m "Deploy website"
git push -f "$(git -C "$ROOT" remote get-url origin)" gh-pages
rm -rf "$TMP"
