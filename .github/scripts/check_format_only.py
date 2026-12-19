#!/usr/bin/env python3
"""Reject semantic edits made by ktlintFormat."""

from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

TOKEN_RE = re.compile(
    r'(?P<WS>\s+)|'
    r'(?P<LINE_COMMENT>//[^\n]*)|'
    r'(?P<BLOCK_COMMENT>/\*.*?\*/)|'
    r'(?P<RAW_STRING>""".*?""")|'
    r'(?P<STRING>"(?:\\.|[^"\\])*")|'
    r"(?P<CHAR>'(?:\\.|[^'\\])*')|"
    r'(?P<BACKTICK>\x60[^\x60]*\x60)|'
    r'(?P<IDENT>[A-Za-z_][A-Za-z0-9_]*)|'
    r'(?P<NUMBER>\d[\w.]*)|'
    r'(?P<OP>===|!==|==|!=|<=|>=|&&|\|\||->|::|\.\.|\?\.|\?:|!!|\+\+|--|\+=|-=|\*=|/=|%=|<<|>>)|'
    r'(?P<PUNCT>.)',
    re.DOTALL,
)
IMPORT_LINE = re.compile(r"^\s*import\s+")


def tokenize(source: str) -> list[tuple[str, str]]:
    """Return significant Kotlin tokens; literal and comment text stays exact."""
    tokens = []
    for match in TOKEN_RE.finditer(source):
        kind = match.lastgroup
        if kind != "WS":
            tokens.append((kind or "PUNCT", match.group()))
    return tokens


def without_trailing_commas(tokens: list[tuple[str, str]]) -> list[tuple[str, str]]:
    result = []
    for index, token in enumerate(tokens):
        if token[1] == ",":
            following = index + 1
            while following < len(tokens) and tokens[following][0] in {
                "LINE_COMMENT",
                "BLOCK_COMMENT",
            }:
                following += 1
            if following < len(tokens) and tokens[following][1] in {")", "]", "}", ">"}:
                continue
        result.append(token)
    return result


def canonical_tokens(source: str) -> list[tuple[str, str]]:
    """Ignore whitespace, import ordering, and trailing commas only."""
    import_lines = []
    body_lines = []
    for line in source.splitlines():
        if IMPORT_LINE.match(line):
            import_lines.append(tokenize(line))
            body_lines.append("")
        else:
            body_lines.append(line)

    canonical_imports = sorted(
        (tuple(without_trailing_commas(tokens)) for tokens in import_lines),
        key=repr,
    )
    body_tokens = without_trailing_commas(tokenize("\n".join(body_lines)))
    return [
        ("IMPORT_BLOCK", repr(canonical_imports)),
        *body_tokens,
    ]


def equivalent(original: str, formatted: str) -> bool:
    return canonical_tokens(original) == canonical_tokens(formatted)


def git(*args: str) -> str:
    return subprocess.check_output(["git", *args], text=True)


def main() -> int:
    paths = [path for path in git("diff", "--name-only").splitlines() if path]
    print("Modified files:")
    if not paths:
        print("(none)")
        print("Formatting-only guard: PASSED")
        return 0

    failed = False
    for name in paths:
        print(f"- {name}")
        if Path(name).suffix not in {".kt", ".kts"}:
            print(f"  ERROR: non-Kotlin file modified: {name}")
            failed = True
            continue
        try:
            original = git("show", f"HEAD:{name}")
            current = Path(name).read_text(encoding="utf-8")
            matches = equivalent(original, current)
        except (subprocess.CalledProcessError, OSError) as error:
            print(f"  ERROR: unable to compare file: {error}")
            failed = True
            continue
        print("  OK: formatting-only change" if matches else "  ERROR: non-formatting token change")
        failed = failed or not matches

    print("Formatting-only guard: " + ("FAILED" if failed else "PASSED"))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
