#!/usr/bin/env python3
"""Reject ktlintFormat changes that alter anything beyond whitespace/trailing commas."""

from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path


def git(*args: str) -> str:
    return subprocess.check_output(["git", *args], text=True)


def normalize(source: str) -> str:
    source = re.sub(r"\s+", "", source)
    return re.sub(r",(?=[)\]}])", "", source)


def main() -> int:
    paths = [path for path in git("diff", "--name-only").splitlines() if path]
    print("Modified files:")
    if not paths:
        print("(none)")
        return 0

    failed = False
    for name in paths:
        print(f"- {name}")
        if Path(name).suffix != ".kt":
            print(f"  ERROR: non-Kotlin file modified: {name}")
            failed = True
            continue

        try:
            original = git("show", f"HEAD:{name}")
            current = Path(name).read_text(encoding="utf-8")
        except (subprocess.CalledProcessError, OSError) as error:
            print(f"  ERROR: unable to compare file: {error}")
            failed = True
            continue

        if normalize(original) != normalize(current):
            print(f"  ERROR: non-formatting change detected: {name}")
            failed = True
        else:
            print(f"  OK: formatting-only change: {name}")

    if failed:
        print("Formatting-only guard: FAILED")
        return 1

    print("Formatting-only guard: PASSED")
    return 0


if __name__ == "__main__":
    sys.exit(main())
