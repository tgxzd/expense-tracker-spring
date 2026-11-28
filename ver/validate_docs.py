#!/usr/bin/env python3
"""Check local Markdown links in repository documentation."""

import re
import sys
from pathlib import Path
from urllib.parse import unquote


ROOT = Path(__file__).resolve().parents[1]
FILES = [ROOT / "README.md", ROOT / "AI-JOURNAL.md",
         *sorted((ROOT / "docs").glob("*.md")), *sorted((ROOT / "api").glob("*.md"))]


def main():
    broken = []
    checked = 0
    for document in FILES:
        for target in re.findall(r"\[[^\]]+\]\(([^)]+)\)", document.read_text()):
            if target.startswith(("http://", "https://", "#", "mailto:")):
                continue
            path = unquote(target.split("#", 1)[0])
            if not path:
                continue
            checked += 1
            if not (document.parent / path).exists():
                broken.append(f"{document.relative_to(ROOT)}: {target}")
    for item in broken:
        print(f"FAIL broken link: {item}", file=sys.stderr)
    if broken:
        return 1
    print(f"PASS {checked} local Markdown links")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
