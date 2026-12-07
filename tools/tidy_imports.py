"""Tidies the imports of the mod's Java sources.

Run from the repo root:  python3 tools/tidy_imports.py [--check]

  * Fully qualified names of the mod's own classes in code (io.github.n252g2.beyonder.core.Equipment)
    become imports, unless that would clash with another class of the same simple name.
  * Imports nothing uses are removed.
  * Imports are sorted alphabetically (com, io, java, javax, net, org); static imports go last.

With --check it changes nothing and exits non-zero if any file would change.
"""
import glob
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
JAVA = os.path.join(ROOT, "src", "main", "java")

IMPORT = re.compile(r"^import (static )?([\w.]+?)(\.\*)?;[ \t]*\n", re.M)
QUALIFIED = re.compile(r"(?<![\w.])(io\.github\.n252g2\.beyonder(?:\.[a-z_]\w*)*)\.([A-Z]\w*)")
NON_CODE = re.compile(r'/\*.*?\*/|//[^\n]*|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'', re.S)


def code_spans(text):
    """Splits text into (is_code, piece) parts: comments and string literals are not code."""
    pos = 0
    for m in NON_CODE.finditer(text):
        if m.start() > pos:
            yield True, text[pos:m.start()]
        yield False, m.group(0)
        pos = m.end()
    if pos < len(text):
        yield True, text[pos:]


def tidy(text):
    pm = re.search(r"^package ([\w.]+);[ \t]*\n", text, re.M)
    if not pm:
        return text
    package = pm.group(1)
    found = list(IMPORT.finditer(text))
    end = found[-1].end() if found else pm.end()
    body = text[end:]

    plain = set()
    statics = set()
    for m in found:
        name = m.group(2) + (m.group(3) or "")
        (statics if m.group(1) else plain).add(name)
    simple = {n.rsplit(".", 1)[-1]: n for n in plain if not n.endswith("*")}

    def lift(match):
        pkg, cls = match.group(1), match.group(2)
        full = f"{pkg}.{cls}"
        if cls in simple and simple[cls] != full:
            return match.group(0)  # another class has that simple name here
        simple[cls] = full
        plain.add(full)
        return cls

    body = "".join(QUALIFIED.sub(lift, piece) if is_code else piece for is_code, piece in code_spans(body))

    words = set()
    for is_code, piece in code_spans(body):
        if is_code:
            words.update(re.findall(r"\b[A-Za-z_]\w*\b", piece))
        elif piece.startswith("/**") or piece.startswith("/*"):
            # {@link Foo} in Javadoc counts as a use, so the link keeps working
            words.update(re.findall(r"\{@link(?:plain)?\s+([A-Z]\w*)", piece))

    keep = sorted(n for n in plain
                  if (n.endswith("*") or n.rsplit(".", 1)[-1] in words) and n.rsplit(".", 1)[0] != package)
    keep_static = sorted(n for n in statics if n.endswith("*") or n.rsplit(".", 1)[-1] in words)

    lines = [f"import {n};" for n in keep]
    if keep_static:
        lines += [""] + [f"import static {n};" for n in keep_static]
    head = text[:pm.end()]
    imports = ("\n" + "\n".join(lines) + "\n") if lines else ""
    return head + imports + "\n" + body.lstrip("\n")


def main():
    check = "--check" in sys.argv
    changed = []
    for path in sorted(glob.glob(os.path.join(JAVA, "**", "*.java"), recursive=True)):
        with open(path, encoding="utf-8") as f:
            text = f.read()
        new = tidy(text)
        if new != text:
            changed.append(os.path.relpath(path, ROOT))
            if not check:
                with open(path, "w", encoding="utf-8") as f:
                    f.write(new)
    for c in changed:
        print(("would tidy " if check else "tidied ") + c)
    if check and changed:
        sys.exit(1)


if __name__ == "__main__":
    main()
