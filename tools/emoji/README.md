# The emoji table

`generate.py` writes `uise-emoji/src/main/res/raw/uise_emoji.txt`, the table of the emoji picker. It needs Python 3
and nothing else.

```sh
python3 tools/emoji/generate.py <path of a uise-desktop checkout>
```

It reads:

| Source | What it gives |
|---|---|
| Unicode `emoji-test.txt` (version and sha256 pinned in the script) | the emoji, their order, groups and names, and the skin tone variants |
| [gemoji](https://github.com/github/gemoji) `db/emoji.json` (commit and sha256 pinned) | more search words |
| uise-desktop, `src/emojiicontable.inc` | the emoji of the desktop's icon pack, their icon ids and search words |
| uise-desktop, `src/reactioniconpack.cpp` | the 54 common emoji and the 7 basic reactions among them |

The two pinned files are downloaded, or given with `--emoji-test` and `--gemoji`. The output is committed; do not
edit it by hand. See `NOTICE` for the licences.

The tool stops, and writes nothing, when:

- an emoji of the desktop pack is not in `emoji-test.txt` in the same form,
- two icon ids are equal,
- an emoji has some of the five skin tone variants but not all of them,
- the table is larger than 120 KB.

To move to a newer Unicode or gemoji version, change the constants at the top of the script and run it.

## Format

One line per record, fields separated by tabs; `#` starts a comment.

| Line | Fields |
|---|---|
| `V` | the Unicode version, the gemoji commit |
| `Q` | the icon ids of the basic reactions |
| `C` | the icon ids of the other common emoji |
| `G` | the id of a group; the emoji after it belong to it |
| `E` | the emoji, its name, more search words, its icon id, its five skin tone variants; empty fields at the end are left out |

Only the variants with one skin tone are listed: an emoji with two people has no mixed pairs here.
