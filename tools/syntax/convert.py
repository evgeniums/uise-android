#!/usr/bin/env python3
"""Writes the word tables of the syntax highlighter from those of uise-desktop. See README.md."""

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TARGET = ROOT / "uise-markdown/src/main/kotlin/com/decfile/uise/markdown/syntax/UiseSyntaxWords.kt"
LICENSE = (ROOT / "uise-markdown/src/main/kotlin/com/decfile/uise/markdown/UiseMarkdownText.kt").read_text().split("package ")[0]
BUCKETS = ["Keyword", "Type", "Literal", "Callable"]
WIDTH = 110


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__ + "\nusage: convert.py <uise-desktop checkout>/src/syntaxlanguagedata.cpp")
    source = Path(sys.argv[1]).read_text()
    parts = re.split(r"^SyntaxWordTable (\w+)Words\(\)$", source, flags=re.M)[1:]
    if not parts:
        sys.exit("no word tables found")
    out = [LICENSE, "package com.decfile.uise.markdown.syntax\n\n"]
    out.append("// Written by tools/syntax/convert.py; do not edit. The words come from QSourceHighlite (MIT), see NOTICE.\n\n")
    out.append("internal object UiseSyntaxWords {\n")
    for name, body in zip(parts[::2], parts[1::2]):
        found = re.findall(r'\{"((?:[^"\\]|\\.)*)",SyntaxBucket::(\w+)\}', body)
        if len(found) != body.count("SyntaxBucket::"):
            sys.exit(f"{name}: an entry was not understood")
        out.append(f"    val {name}: Map<String, UiseSyntaxKind> by lazy {{\n        syntaxWords(\n")
        for bucket in BUCKETS:
            words = [w for w, b in found if b == bucket]
            if any(re.search(r'[\s"\\$]', w) for w in words):
                sys.exit(f"{name}: a word needs escaping")
            if not words:
                continue
            lines, line = [], ""
            for word in words:
                if len(line) + len(word) + 1 > WIDTH - 24:
                    lines.append(line)
                    line = ""
                line += word + " "
            lines.append(line)
            text = " +\n                ".join(f'"{l}"' for l in lines)
            out.append(f"            UiseSyntaxKind.{bucket} to\n                {text},\n")
        if {b for _, b in found} - set(BUCKETS):
            sys.exit(f"{name}: unknown bucket")
        out.append("        )\n    }\n\n")
    TARGET.write_text("".join(out).rstrip("\n") + "\n}\n")
    print(f"{len(parts) // 2} languages -> {TARGET.relative_to(ROOT)}")


main()
