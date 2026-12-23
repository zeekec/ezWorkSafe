#!/usr/bin/env python3
"""Word-wrap markdown paragraphs at given width, preserving code/tables/lists."""

import pathlib
import re
import subprocess
import sys
import textwrap


def discover_markdown_files():
    """Return tracked markdown files, falling back to a filesystem walk."""
    try:
        result = subprocess.run(
            ["git", "ls-files", "*.md"],
            check=True, capture_output=True, text=True
        )
        files = [line for line in result.stdout.splitlines() if line.strip()]
        if files:
            return files
    except (OSError, subprocess.CalledProcessError):
        pass

    ignored = {".git", ".gradle", ".opencode", "build", "node_modules"}
    return sorted(
        str(path) for path in pathlib.Path(".").rglob("*.md")
        if not ignored.intersection(path.parts)
    )


def wrap_list_lines(lines, width):
    """Unwrap and rewrap a single list item, preserving its marker prefix."""
    output = []
    paragraph = []

    def flush():
        if not paragraph:
            return
        first = paragraph[0]
        match = re.match(r"^(\s*(?:[-*+]|\d+[.)]|>)\s+)", first)
        if not match:
            output.extend(paragraph)
            paragraph.clear()
            return
        prefix = match.group(1)
        is_quote = prefix.lstrip().startswith(">")
        if is_quote:
            continuation = [
                re.sub(r"^\s*>\s?", "", line).strip()
                for line in paragraph[1:]
            ]
        else:
            continuation = [line.strip() for line in paragraph[1:]]
        text = " ".join([first[len(prefix):].strip()] + continuation)
        output.append(
            textwrap.fill(
                text,
                width=width,
                initial_indent=prefix,
                subsequent_indent=prefix if is_quote else " " * len(prefix),
                break_long_words=False,
                break_on_hyphens=False,
            )
        )
        paragraph.clear()

    for line in lines:
        if not line.strip():
            flush()
            output.append("")
        else:
            paragraph.append(line)
    flush()
    return output


def wrap_file(path, width=120):
    with open(path) as f:
        lines = f.readlines()

    has_trailing_newline = lines and lines[-1].endswith('\n')
    cleaned = [l.rstrip('\n') for l in lines]
    result = []
    i = 0
    n = len(cleaned)

    while i < n:
        line = cleaned[i]

        # Fenced code block — copy verbatim
        if line.lstrip().startswith('```') or line.lstrip().startswith('~~~'):
            result.append(line)
            i += 1
            while i < n:
                result.append(cleaned[i])
                if cleaned[i].lstrip().startswith('```') or cleaned[i].lstrip().startswith('~~~'):
                    i += 1
                    break
                i += 1
            continue

        # Indented code block (4+ spaces) — copy verbatim
        if re.match(r'^( {4,}|\t)', line):
            result.append(line)
            i += 1
            continue

        # Table row — copy verbatim
        if '|' in line.strip() and (line.strip().startswith('|') or line.strip().endswith('|') or line.strip().startswith('|--')):
            result.append(line)
            i += 1
            continue

        # Blank line
        if not line.strip():
            result.append('')
            i += 1
            continue

        # Structural single-line elements — copy verbatim
        stripped = line.strip()
        is_structural_single = (
            stripped.startswith('#') or
            stripped == '---' or stripped == '___' or stripped == '***' or
            stripped.startswith('<!--') or
            re.match(r'^\[.*\]:\s', stripped) or  # link reference def
            stripped.startswith('![') or  # image
            stripped.startswith('[![')  # badge image link
        )
        if is_structural_single:
            result.append(line)
            i += 1
            continue

        # List item or blockquote — wrap individually
        list_match = re.match(r'^(\s*[-*+] |\s*\d+[.)] |\s*> )', line)
        if list_match:
            prefix = list_match.group(1)
            # Collect continuation lines (indented text following a list item)
            list_lines = [line]
            i += 1
            while i < n:
                next_line = cleaned[i]
                # Continuation: blank line before next item ends the list block
                if not next_line.strip():
                    # Check if next non-blank is a list item (then blank is separator)
                    peek = i + 1
                    while peek < n and not cleaned[peek].strip():
                        peek += 1
                    if peek < n and re.match(r'^(\s*[-*+] |\s*\d+[.)] )', cleaned[peek]):
                        # Blank line between list items is a separator - preserve it
                        list_lines.append('')
                        i += 1
                        continue
                    # End of list block
                    break
                # Don't grab structural elements
                if re.match(r'^( {4,}|\t)', next_line) or next_line.lstrip().startswith('```'):
                    break
                if '|' in next_line.strip() and (next_line.strip().startswith('|') or next_line.strip().endswith('|')):
                    break
                # Another list item at the same level or deeper ends this one
                if re.match(r'^(\s*[-*+] |\s*\d+[.)] )', next_line):
                    # This is a new list item — end current item
                    break
                list_lines.append(next_line)
                i += 1

            result.extend(wrap_list_lines(list_lines, width))
            continue

        # Regular paragraph — collect lines, unwrap, rewrap
        para_lines = [line]
        i += 1
        while i < n:
            l = cleaned[i]
            if not l.strip():
                break
            # Stop at structural elements
            if (l.lstrip().startswith('```') or l.lstrip().startswith('~~~') or
                re.match(r'^( {4,}|\t)', l) or
                ('|' in l.strip() and (l.strip().startswith('|') or l.strip().endswith('|'))) or
                l.strip().startswith('#') or
                l.strip() == '---' or l.strip() == '___' or l.strip() == '***' or
                l.strip().startswith('<!--') or
                l.strip().startswith('[![') or
                re.match(r'^(\s*[-*+] |\s*\d+[.)] )', l) or
                re.match(r'^\[.*\]:\s', l.strip())):
                break
            para_lines.append(l)
            i += 1

        if not para_lines:
            continue

        # Unwrap into single text
        text = ' '.join(l.strip() for l in para_lines)
        text = re.sub(r' +', ' ', text)

        # Wrap
        wrapped = textwrap.fill(
            text,
            width=width,
            break_long_words=False,
            break_on_hyphens=False,
            replace_whitespace=False
        )
        result.append(wrapped)

    out = '\n'.join(result)
    if has_trailing_newline:
        out += '\n'

    with open(path, 'w') as f:
        f.write(out)


if __name__ == '__main__':
    files = sys.argv[1:] or discover_markdown_files()
    for f in files:
        wrap_file(f)
        print(f"  Wrapped: {f}")
