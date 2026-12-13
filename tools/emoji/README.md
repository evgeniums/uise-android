# Emoji table

`uise-markdown` draws a text that is nothing but one to three emoji large. Which code points count as emoji is the
set of the emoji pack of [uise-desktop](https://github.com/evgeniums/uise-desktop) (generated there from
Noto Emoji and gemoji), so that a phone and a desktop agree. The platform's own "is emoji" property is not used:
it is true for digits, `#`, `*` and the skin-tone modifiers.

`convert.py` writes `uise-markdown/src/main/kotlin/com/decfile/uise/markdown/UiseEmojiTable.kt`. It needs Python 3
and nothing else.

```sh
python3 tools/emoji/convert.py <uise-desktop checkout>/src/emojiicontable.inc
```

The written file is committed; do not edit it by hand. After running the converter, run `./gradlew spotlessApply`
and the tests.
