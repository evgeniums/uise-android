# Words of the syntax highlighter

`convert.py` writes `UiseSyntaxWords.kt` of `uise-markdown`: the keywords, types, literals and functions of each
language, as [uise-desktop](https://github.com/evgeniums/uise-desktop) has them, so that a phone and a desktop colour
code the same way. The words come from QSourceHighlite (MIT, see `NOTICE`). It needs Python 3 and nothing else.

```sh
python3 tools/syntax/convert.py <uise-desktop checkout>/src/syntaxlanguagedata.cpp
```

The written file is committed; do not edit it by hand.
