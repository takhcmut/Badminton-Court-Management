#!/usr/bin/env python3
"""
Scan frontend/src and backend/src for lines that likely contain Vietnamese text.

Usage:
  python scan_vietnamese.py
  python scan_vietnamese.py /path/to/project/root

If no root path is given, the current working directory is used.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

# Vietnamese-specific letters with diacritics + đ/Đ
VIETNAMESE_CHAR_RE = re.compile(
    r"[àáạảãâầấậẩẫăằắặẳẵ"
    r"èéẹẻẽêềếệểễ"
    r"ìíịỉĩ"
    r"òóọỏõôồốộổỗơờớợởỡ"
    r"ùúụủũưừứựửữ"
    r"ỳýỵỷỹ"
    r"đ"
    r"ÀÁẠẢÃÂẦẤẬẨẪĂẰẮẶẲẴ"
    r"ÈÉẸẺẼÊỀẾỆỂỄ"
    r"ÌÍỊỈĨ"
    r"ÒÓỌỎÕÔỒỐỘỔỖƠỜỚỢỞỠ"
    r"ÙÚỤỦŨƯỪỨỰỬỮ"
    r"ỲÝỴỶỸ"
    r"Đ]"
)

DEFAULT_DIRS = ["frontend/src", "backend/src"]
SKIP_DIR_NAMES = {
    "node_modules",
    "dist",
    "build",
    "target",
    ".git",
    ".idea",
    ".vscode",
    "__pycache__",
}
TEXT_EXTENSIONS = {
    ".js", ".jsx", ".ts", ".tsx", ".css", ".scss", ".sass", ".less",
    ".html", ".htm", ".json", ".md", ".txt", ".yml", ".yaml", ".xml",
    ".java", ".kt", ".kts", ".groovy", ".properties",
    ".py", ".sql", ".sh"
}


def is_probably_text_file(path: Path) -> bool:
    return path.suffix.lower() in TEXT_EXTENSIONS


def iter_files(base_dir: Path):
    for path in base_dir.rglob("*"):
        if not path.is_file():
            continue
        if any(part in SKIP_DIR_NAMES for part in path.parts):
            continue
        if not is_probably_text_file(path):
            continue
        yield path


def find_matches_in_file(path: Path, root: Path):
    matches = []
    try:
        content = path.read_text(encoding="utf-8")
    except UnicodeDecodeError:
        try:
            content = path.read_text(encoding="utf-8-sig")
        except UnicodeDecodeError:
            try:
                content = path.read_text(encoding="latin-1")
            except Exception as exc:
                return [(
                    str(path.relative_to(root)),
                    0,
                    0,
                    f"[READ_ERROR] {exc}"
                )]
    except Exception as exc:
        return [(
            str(path.relative_to(root)),
            0,
            0,
            f"[READ_ERROR] {exc}"
        )]

    for line_no, line in enumerate(content.splitlines(), start=1):
        m = VIETNAMESE_CHAR_RE.search(line)
        if m:
            matches.append((
                str(path.relative_to(root)),
                line_no,
                m.start() + 1,
                line.rstrip()
            ))
    return matches


def main():
    parser = argparse.ArgumentParser(
        description="Scan frontend/src and backend/src for Vietnamese text."
    )
    parser.add_argument(
        "root",
        nargs="?",
        default=".",
        help="Project root directory. Defaults to current working directory."
    )
    parser.add_argument(
        "--dirs",
        nargs="*",
        default=DEFAULT_DIRS,
        help="Directories to scan relative to root."
    )
    args = parser.parse_args()

    root = Path(args.root).resolve()
    if not root.exists():
        print(f"Root does not exist: {root}", file=sys.stderr)
        sys.exit(2)

    total_matches = 0
    scanned_files = 0
    missing_dirs = []

    for rel_dir in args.dirs:
        abs_dir = (root / rel_dir).resolve()
        if not abs_dir.exists():
            missing_dirs.append(rel_dir)
            continue

        for file_path in iter_files(abs_dir):
            scanned_files += 1
            for rel_path, line_no, col_no, text in find_matches_in_file(file_path, root):
                total_matches += 1
                print(f"{rel_path}:{line_no}:{col_no}: {text}")

    if missing_dirs:
        print("\n[WARN] Missing directories:", file=sys.stderr)
        for d in missing_dirs:
            print(f"  - {d}", file=sys.stderr)

    print(
        f"\nDone. Scanned {scanned_files} files. Found {total_matches} matching lines.",
        file=sys.stderr
    )

    sys.exit(1 if total_matches > 0 else 0)


if __name__ == "__main__":
    main()
