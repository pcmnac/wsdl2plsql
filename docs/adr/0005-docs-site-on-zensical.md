---
description: "Decision: build the documentation site with Zensical and publish it to GitHub Pages."
---

# 0005. Documentation site on Zensical

- Status: Accepted
- Date: 2026-12-12

## Context

The README and four ADRs were all the documentation. A tool that generates code needs diagrams, a guided tour of the output and
a reference for the options, and the sister project perilaku already publishes such a site.

## Decision

- Markdown under `docs/`, built with Zensical (reads `mkdocs.yml`, Material theme) in `strict` mode, so broken links fail the build.
- Mermaid diagrams in the pages; the pinned Mermaid bundle is fetched and integrity-checked by `scripts/fetch-mermaid.sh` instead of
  loaded from a CDN at view time. SVG images live in `docs/images/`.
- `docs.yml` builds on pull requests that touch the docs and publishes to GitHub Pages from `main`. Python dependencies are
  hash-pinned in `requirements-docs.txt`; Actions are pinned by SHA.
- Generated examples shown in the docs come from `examples/`, checked by `ExamplesTest`, so they cannot drift from the tool.

## Consequences

- GitHub Pages must be set to deploy from GitHub Actions in the repository settings (one-time, by the owner).
- Documentation changes are reviewed like code.
