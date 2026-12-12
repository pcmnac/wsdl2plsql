#!/usr/bin/env python3
"""Adds the files that make the documentation easy for AI assistants and crawlers to use.

Run after `zensical build` (the docs workflow does). It writes into the built site (_site):

  llms.txt        index of the project and its pages (https://llmstxt.org)
  llms-full.txt   every page in one Markdown file
  <page>.md       the Markdown source of each page, next to its HTML
  JSON-LD         schema.org SoftwareApplication data in the home page

It fails when a page listed in the nav is missing, so the files cannot silently go stale.
Standard library only.
"""
import json
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DOCS = ROOT / "docs"
SITE = ROOT / "_site"
CONFIG = (ROOT / "mkdocs.yml").read_text(encoding="utf-8")

BASE = re.search(r"^site_url:\s*(\S+)", CONFIG, re.M).group(1).rstrip("/")
NAME = re.search(r"^site_name:\s*(.+)$", CONFIG, re.M).group(1).strip()
SUMMARY = re.search(r"^site_description:\s*(.+)$", CONFIG, re.M).group(1).strip()
REPO = re.search(r"^repo_url:\s*(\S+)", CONFIG, re.M).group(1).rstrip("/")


def nav():
    """(section, title, path) for every page of the nav, in order."""
    block = CONFIG.split("\nnav:\n", 1)[1]
    entries, section = [], "Documentation"
    for line in block.splitlines():
        m = re.match(r"^(\s*)- (?:(.+?):\s*)?(\S+\.md)\s*$", line)
        if m:
            indent, title, path = m.groups()
            entries.append((section, title, path))
            continue
        m = re.match(r"^\s*- (.+?):\s*$", line)
        if m:
            section = m.group(1)
    return entries


def read_page(path):
    file = DOCS / path
    if not file.is_file():
        sys.exit(f"build-ai-files: nav lists {path}, which does not exist in docs/")
    raw = file.read_text(encoding="utf-8")
    front = re.match(r"^---\n(.*?)\n---\n", raw, re.S)
    text = raw[front.end():].lstrip("\n") if front else raw
    described = re.search(r"^description:\s*\"?(.*?)\"?\s*$", front.group(1), re.M) if front else None
    title = re.search(r"^#\s+(.+)$", text, re.M)
    first = described.group(1).strip() if described else ""
    for block in ([] if first else re.split(r"\n\s*\n", text)):
        block = block.strip()
        if block and not block.startswith(("#", "!", "```", "|", "-", ">", "<", "---")):
            first = " ".join(block.split())
            break
    return text, (title.group(1).strip() if title else path), first


def page_url(path):
    if path == "index.md":
        return f"{BASE}/"
    return f"{BASE}/{path[:-3]}/" if not path.endswith("README.md") else f"{BASE}/{path[:-9]}"


def main():
    if not SITE.is_dir():
        sys.exit("build-ai-files: run `zensical build` first (no _site/)")

    pages = nav()
    sections = {}
    full = [f"# {NAME}\n\n> {SUMMARY}\n\nSource: {REPO}\nDocumentation: {BASE}/\n"]
    for section, title, path in pages:
        text, found_title, first = read_page(path)
        label = title or found_title
        md_copy = SITE / path
        md_copy.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(DOCS / path, md_copy)
        sections.setdefault(section, []).append((label, f"{BASE}/{path}", first))
        full.append(f"\n\n---\n\n<!-- {BASE}/{path} -->\n\n{text.strip()}\n")

    index = [f"# {NAME}\n", f"> {SUMMARY}\n"]
    index.append(
        "wsdl2plsql is a Java 21 command-line program. Input: a WSDL (SOAP 1.1 or 1.2, document or RPC style, "
        "from a file or URL). Output: an Oracle PL/SQL package (specification, body and a test script) with "
        "one typed function per operation, calling the service with UTL_HTTP. No runtime dependency in the database.\n"
    )
    index.append(f"Source code, issues and releases: {REPO}\n")
    for section, items in sections.items():
        index.append(f"\n## {section}\n")
        for label, url, first in items:
            index.append(f"- [{label}]({url})" + (f": {first}" if first else ""))
    index.append("\n## Optional\n")
    index.append(f"- [Full documentation in one file]({BASE}/llms-full.txt)")
    index.append(f"- [Changelog]({REPO}/blob/main/CHANGELOG.md)")
    index.append(f"- [Agent instructions for contributors]({REPO}/blob/main/AGENTS.md)")
    index.append(f"- [Examples with generated output]({REPO}/tree/main/examples)")
    (SITE / "llms.txt").write_text("\n".join(index) + "\n", encoding="utf-8")
    (SITE / "llms-full.txt").write_text("".join(full), encoding="utf-8")

    ld = {
        "@context": "https://schema.org",
        "@type": "SoftwareApplication",
        "name": NAME,
        "description": SUMMARY,
        "applicationCategory": "DeveloperApplication",
        "operatingSystem": "Any (Java 21)",
        "programmingLanguage": "Java",
        "license": "https://opensource.org/licenses/MIT",
        "url": f"{BASE}/",
        "codeRepository": REPO,
        "offers": {"@type": "Offer", "price": "0", "priceCurrency": "USD"},
    }
    home = SITE / "index.html"
    html = home.read_text(encoding="utf-8")
    tag = '<script type="application/ld+json">' + json.dumps(ld) + "</script>"
    if "application/ld+json" not in html:
        home.write_text(html.replace("</head>", tag + "</head>", 1), encoding="utf-8")

    print(f"build-ai-files: {len(pages)} pages -> llms.txt, llms-full.txt, .md copies, JSON-LD")


main()
