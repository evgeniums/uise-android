# Tabler icons

`convert.py` turns [Tabler Icons](https://tabler.io/icons) (MIT, see `NOTICE`) into Android vector drawables.
It needs Python 3 and nothing else.

```sh
python3 tools/tabler/convert.py <path of a tabler-icons checkout>
```

It reads `icons.txt` and writes `uise/src/main/res/drawable/uise_ic_<name>.xml` (filled icons:
`uise_ic_<name>_filled.xml`) and the list `uiseIconEntries` in `UiseIconList.kt`. Both are committed; do not edit
them by hand.

To add an icon, add a line to `icons.txt`, run the converter and record the screenshots again. Add `mirror` to
an icon that points along the reading direction. Only `<path>` elements are converted: the tool stops with an
error on anything else, so that no part of an icon is lost.
