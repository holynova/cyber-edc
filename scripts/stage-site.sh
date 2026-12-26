#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
version=$(node -p "require('./package.json').version")
file="CyberEDC-$version.apk"
grep -q "/downloads/$file" site/index.html
(cd dist/public && shasum -a 256 -c "$file.sha256")
grep -q "$(shasum -a 256 "dist/public/$file" | cut -d ' ' -f 1)" site/index.html
mkdir -p site/downloads
cp "dist/public/$file" "dist/public/$file.sha256" site/downloads/
