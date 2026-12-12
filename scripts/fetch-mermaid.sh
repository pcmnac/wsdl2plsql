#!/usr/bin/env bash
# Downloads the pinned Mermaid release from the npm registry, verifies its integrity hash and extracts the browser bundle into
# docs/javascripts/ so the documentation site never loads scripts from a CDN at view time (Material for MkDocs would otherwise
# fetch an unpinned Mermaid from unpkg.com). Bump VERSION and INTEGRITY together (see `npm view mermaid@<v> dist.integrity`).
set -euo pipefail

VERSION=11.17.2
INTEGRITY='sha512-V6K3C8EBdEsPFZXSKMJe6ppQOENxuHARr9GvHX4hh47lAbhMRD9qf4oEK7LoaRQxULMa80/qt5gHO73aCleBBg=='

root="$(cd "$(dirname "$0")/.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

curl -fsSL "https://registry.npmjs.org/mermaid/-/mermaid-${VERSION}.tgz" -o "$tmp/mermaid.tgz"
actual="sha512-$(openssl dgst -sha512 -binary "$tmp/mermaid.tgz" | openssl base64 -A)"
if [ "$actual" != "$INTEGRITY" ]; then
  echo "Mermaid ${VERSION}: integrity mismatch (got $actual)" >&2
  exit 1
fi
mkdir -p "$root/docs/javascripts"
tar -xzf "$tmp/mermaid.tgz" -C "$tmp" package/dist/mermaid.min.js
cp "$tmp/package/dist/mermaid.min.js" "$root/docs/javascripts/mermaid.min.js"
echo "Mermaid ${VERSION} ready in docs/javascripts/mermaid.min.js"
