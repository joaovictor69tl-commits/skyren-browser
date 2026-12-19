#!/usr/bin/env python3
"""Token-aware guard for ktlintFormat-only changes."""

from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

TOKEN_RE = re.compile(
    r'(?P<WS>\s+)|(?P<COMMENT>//[^\n]*|/\*.*?\*/)|'
    r'(?P<RAW>""".*?""")|(?P<STRING>"(?:\\.|[^"\\])*")|'
    r"(?P<CHAR>'(?:\\.|[^'\\])*')|(?P<ID>[A-Za-z_][A-Za-z0-9_]*)|"
    r'(?P<NUMBER>\d[\w.]*)|(?P<OP>===|!==|==|!=|<=|>=|&&|\|\||'
    r'->|::|\.\.|\?\.|\?:|!!|\+\+|--|\+=|-=|\*=|/=|%=|<<|>>)|'
    r'(?P<PUNCT>.)',
    re.DOTALL,
)


def tokenize(source: str) -> list[tuple[str, str, int]]:
    result = []
    for match in TOKEN_RE.finditer(source):
        kind = match.lastgroup
        if kind == "WS":
            continue
        line = source.count("\n", 0, match.start()) + 1
        result.append((kind or "PUNCT", match.group(), line))
    return result


def canonical_tokens(source: str) -> list[tuple[str, str]]:
    tokens = tokenize(source)
    filtered = []
    for index, token in enumerate(tokens):
        if token[1] == ",":
            following = index + 1
            while following < len(tokens) and tokens[following][0] == "COMMENT":
                following += 1
            if following < len(tokens) and tokens[following][1] in (")", "]", "}"):
                continue
        filtered.append(token)
    tokens = filtered

    imports = []
    index = 0
    while index < len(tokens):
        if tokens[index][0] == "ID" and tokens[index][1] == "import":
            end = index + 1
            while end < len(tokens) and tokens[end][2] == tokens[index][2]:
                end += 1
            imports.append((index, end, tokens[index:end]))
            index = end
        else:
            index += 1
    if len(imports) > 1:
        removed = {position for start, end, _ in imports for position in range(start, end)}
        first = imports[0][0]
        remainder = [token for pos, token in enumerate(tokens) if pos not in removed]
        insertion = sum(pos not in removed for pos in range(first))
        ordered = sorted(
            (group for _, _, group in imports),
            key=lambda group: tuple((token[0], token[1]) for token in group),
        )
        flat = [token for group in ordered for token in group]
        tokens = remainder[:insertion] + flat + remainder[insertion:]
    return [(kind, value) for kind, value, _ in tokens]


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
