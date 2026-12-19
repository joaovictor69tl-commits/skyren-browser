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
IMPORT_RE = re.compile(r'^\s*import\s+([^\s]+(?:\s+as\s+[^\s]+)?)\s*(?://(.*))?$')


def tokenize(source: str) -> list[tuple[str, str]]:
    result = []
    for match in TOKEN_RE.finditer(source):
        kind = match.lastgroup
        if kind != "WS":
            result.append((kind or "PUNCT", match.group()))
    return result


def split_imports(source: str) -> tuple[list[str], str, list[str]]:
    imports: list[str] = []
    body: list[str] = []
    import_comments: list[str] = []
    for line in source.splitlines():
        match = IMPORT_RE.match(line)
        if not match:
            body.append(line)
            continue
        imports.append(match.group(1))
        comment = match.group(2)
        if comment is not None:
            import_comments.append("//" + comment)
            body.append("//" + comment)
        else:
            body.append("")
    return imports, "\n".join(body), import_comments


def import_name(declaration: str) -> str | None:
    if declaration.endswith(".*"):
        return None
    if " as " in declaration:
        return declaration.rsplit(" as ", 1)[1]
    return declaration.rsplit(".", 1)[-1]


def equivalent(original: str, formatted: str) -> bool:
    original_imports, original_body, original_comments = split_imports(original)
    formatted_imports, formatted_body, formatted_comments = split_imports(formatted)

    # Imports may be reordered or unused imports may be removed by ktlintFormat.
    # Added or rewritten imports are not formatting-only changes.
    original_set = set(original_imports)
    formatted_set = set(formatted_imports)
    if not formatted_set.issubset(original_set):
        return False

    original_body_tokens = tokenize(original_body)
    for removed in original_set - formatted_set:
        name = import_name(removed)
        if name is None:
            return False
        for index, (kind, value) in enumerate(original_body_tokens):
            if kind != "ID" or value != name:
                continue
            previous = original_body_tokens[index - 1][1] if index > 0 else None
            following = original_body_tokens[index + 1][1] if index + 1 < len(original_body_tokens) else None
            if previous != "." or following == "(":
                return False

    # Comments, including comments attached to imports, remain exact and ordered.
    if original_comments != formatted_comments:
        return False
    return tokenize(original_body) == tokenize(formatted_body)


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
