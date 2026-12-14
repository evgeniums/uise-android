#!/usr/bin/env python3
# Copyright 2026 Evgeny Sidorov (decfile.com)
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
"""Builds the emoji table of :uise-emoji. See README.md next to this file."""

import argparse
import hashlib
import json
import re
import sys
import urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
OUTPUT = ROOT / "uise-emoji" / "src" / "main" / "res" / "raw" / "uise_emoji.txt"

UNICODE_VERSION = "18.0"
EMOJI_TEST_URL = "https://www.unicode.org/Public/18.0.0/emoji/emoji-test.txt"
EMOJI_TEST_SHA256 = "8f3735cda1f92a779d78af67cf86066bb1f07143dc22f2ac29394d9bc57ab21a"

GEMOJI_COMMIT = "fadaeaf1f1a9be82b321316a6c5502e43138b2f6"
GEMOJI_URL = "https://raw.githubusercontent.com/github/gemoji/" + GEMOJI_COMMIT + "/db/emoji.json"
GEMOJI_SHA256 = "b174ae2aeb321b52f64adb9ff412f966a7f338839d780784dd15dcad702c2dd6"

MAX_OUTPUT_BYTES = 120 * 1024

# The groups of emoji-test.txt and the category ids of the table. "Component" (skin and hair swatches) is left out.
GROUPS = {
    "Smileys & Emotion": "smileys-emotion",
    "People & Body": "people-body",
    "Animals & Nature": "animals-nature",
    "Food & Drink": "food-drink",
    "Travel & Places": "travel-places",
    "Activities": "activities",
    "Objects": "objects",
    "Symbols": "symbols",
    "Flags": "flags",
}
SKIPPED_GROUPS = {"Component"}

VARIATION_16 = "️"
TONES = ["\U0001F3FB", "\U0001F3FC", "\U0001F3FD", "\U0001F3FE", "\U0001F3FF"]
BASIC_COUNT = 7


def fail(message):
    sys.exit("error: " + message)


def fetch(given, url, sha256):
    """The bytes of a pinned source, from a file of the command line or from the network."""
    data = Path(given).read_bytes() if given else urllib.request.urlopen(url, timeout=60).read()
    actual = hashlib.sha256(data).hexdigest()
    if actual != sha256:
        fail("%s: sha256 is %s, expected %s" % (given or url, actual, sha256))
    return data.decode("utf-8")


def bare(sequence):
    """A sequence without variation selectors and skin tones: what a base and its variants share."""
    return "".join(c for c in sequence if c != VARIATION_16 and c not in TONES)


def read_emoji_test(text):
    """Returns the fully-qualified emoji as dicts, in the order of the file, with their uniform tone variants."""
    emoji = []
    variants = []
    group = None
    line_pattern = re.compile(r"^([0-9A-F ]+?)\s*;\s*fully-qualified\s*#\s*\S+\s+E\d+\.\d+\s+(.+)$")
    for line in text.splitlines():
        if line.startswith("# group:"):
            group = line.split(":", 1)[1].strip()
            if group not in GROUPS and group not in SKIPPED_GROUPS:
                fail("unknown group " + group)
            continue
        match = line_pattern.match(line)
        if not match or group in SKIPPED_GROUPS:
            continue
        sequence = "".join(chr(int(code, 16)) for code in match.group(1).split())
        tones = {c for c in sequence if c in TONES}
        if not tones:
            emoji.append({"text": sequence, "name": match.group(2), "group": GROUPS[group], "tones": {}})
        elif len(tones) == 1:
            variants.append((sequence, tones.pop()))
        # Two different tones: a mixed pair, which the picker does not offer.

    by_bare = {}
    for entry in emoji:
        if by_bare.setdefault(bare(entry["text"]), entry) is not entry:
            fail("two emoji differ only in variation selectors: " + entry["name"])
    for sequence, tone in variants:
        entry = by_bare.get(bare(sequence))
        if entry is None:
            fail("no base emoji for a tone variant: " + " ".join("%X" % ord(c) for c in sequence))
        if entry["tones"].setdefault(tone, sequence) != sequence:
            fail("two variants of one tone: " + entry["name"])
    for entry in emoji:
        if entry["tones"] and len(entry["tones"]) != len(TONES):
            fail("%s has %d tone variants" % (entry["name"], len(entry["tones"])))
    return emoji, by_bare


def read_desktop_pack(directory):
    """Returns the single-code-point emoji of the desktop pack, by their text, and the curated ids in order."""
    generated = (directory / "src" / "emojiicontable.inc").read_text(encoding="utf-8")
    pattern = re.compile(
        r'^\s*\{0x([0-9A-F]+),"([^"]*)",\{([^}]*)\},"((?:[^"\\]|\\.)*)","[^"]*",(true|false),\{(.*)\}\},?\s*$'
    )
    pack = {}
    for line in generated.splitlines():
        if not line.lstrip().startswith("{0x"):
            continue
        match = pattern.match(line)
        if not match:
            fail("unreadable line of emojiicontable.inc: " + line.strip())
        code, shortcode, aliases, description, selector, keywords = match.groups()
        code = int(code, 16)
        pack[code] = {
            "text": chr(code) + (VARIATION_16 if selector == "true" else ""),
            "id": shortcode,
            "words": [description] + re.findall(r'"([^"]*)"', aliases) + re.findall(r'"([^"]*)"', keywords),
        }

    source = (directory / "src" / "reactioniconpack.cpp").read_text(encoding="utf-8")
    table = source.split("const CuratedIconEntry curatedIcons[]={", 1)[1].split("\n};", 1)[0]
    entry_pattern = re.compile(r'^\s*\{"([^"]+)",\s*0x([0-9A-F]+),\s*(true|false),(.*)\},\s*$', re.MULTILINE)
    curated = []
    basics = 0
    for icon_id, code, basic, rest in entry_pattern.findall(table):
        code = int(code, 16)
        if code not in pack:
            fail("curated icon %s is not in the generated table" % icon_id)
        if basic == "true":
            if basics != len(curated):
                fail("the basic icons are not the first ones")
            basics += 1
        pack[code]["id"] = icon_id
        pack[code]["words"] += [icon_id] + re.findall(r'QT_TRANSLATE_NOOP\("ReactionIconPack","([^"]*)"\)', rest)
        curated.append(icon_id)
    if basics != BASIC_COUNT or len(curated) != table.count('{"'):
        fail("read %d curated icons, %d basic ones" % (len(curated), basics))

    ids = [icon["id"] for icon in pack.values()]
    if len(set(ids)) != len(ids):
        fail("the icon ids are not unique")
    if any(" " in icon_id or "\t" in icon_id for icon_id in ids):
        fail("an icon id has white space")
    return {icon["text"]: icon for icon in pack.values()}, curated


def words_of(phrases):
    """The lower-case words of the phrases, without the punctuation around them, each once."""
    words = {}
    for phrase in phrases:
        for word in phrase.lower().split():
            word = word.strip(":,.!?()“”\"'’")
            if word:
                words[word] = None
    return list(words)


def build(emoji, by_bare, pack, curated, gemoji):
    missing = [text for text in pack if by_bare.get(bare(text), {}).get("text") != text]
    if missing:
        fail("not in emoji-test as written by the desktop: " + ", ".join(pack[t]["id"] for t in missing))

    extra = {}
    for item in gemoji:
        phrases = [item.get("description", "")] + item.get("aliases", []) + item.get("tags", [])
        extra[bare(item["emoji"])] = phrases

    lines = [
        "# Emoji table of uise. Generated by tools/emoji/generate.py, do not edit.",
        "V\t%s\t%s" % (UNICODE_VERSION, GEMOJI_COMMIT),
        "Q\t" + " ".join(curated[:BASIC_COUNT]),
        "C\t" + " ".join(curated[BASIC_COUNT:]),
    ]
    group = None
    for entry in emoji:
        if entry["group"] != group:
            group = entry["group"]
            lines.append("G\t" + group)
        desktop = pack.get(entry["text"])
        name = entry["name"].lower()
        phrases = extra.get(bare(entry["text"]), [])
        if desktop:
            phrases = phrases + desktop["words"]
        named = set(words_of([name]))
        fields = [
            "E",
            entry["text"],
            name,
            " ".join(word for word in words_of(phrases) if word not in named),
            desktop["id"] if desktop else "",
            " ".join(entry["tones"][tone] for tone in TONES if tone in entry["tones"]),
        ]
        lines.append("\t".join(fields).rstrip("\t"))
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("desktop", help="a checkout of uise-desktop")
    parser.add_argument("--emoji-test", help="emoji-test.txt of the pinned version, instead of downloading it")
    parser.add_argument("--gemoji", help="gemoji's db/emoji.json of the pinned commit, instead of downloading it")
    arguments = parser.parse_args()

    emoji, by_bare = read_emoji_test(fetch(arguments.emoji_test, EMOJI_TEST_URL, EMOJI_TEST_SHA256))
    gemoji = json.loads(fetch(arguments.gemoji, GEMOJI_URL, GEMOJI_SHA256))
    pack, curated = read_desktop_pack(Path(arguments.desktop))
    table = build(emoji, by_bare, pack, curated, gemoji).encode("utf-8")
    if len(table) > MAX_OUTPUT_BYTES:
        fail("the table has %d bytes, more than %d" % (len(table), MAX_OUTPUT_BYTES))

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_bytes(table)
    print(
        "%s: %d emoji, %d with tones, %d with an icon id, %d bytes"
        % (OUTPUT.relative_to(ROOT), len(emoji), sum(1 for e in emoji if e["tones"]), len(pack), len(table))
    )


if __name__ == "__main__":
    main()
