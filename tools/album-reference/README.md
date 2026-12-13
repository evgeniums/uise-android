# Album layout reference

`generate.sh` compiles uise-desktop's album layout (`src/albumlayout.cpp`, `src/albumlayoutpresets.cpp`) with
`dump.cpp` and writes `uise/src/test/resources/album-desktop-reference.txt`, which `AlbumDesktopReferenceTest`
compares `uiseAlbumLayout` with.

```sh
tools/album-reference/generate.sh <uise-desktop directory> [output file]
```

It needs `clang++` (or `CXX`) and Qt 6, found through `qmake` or `QT_LIBS`. It compiles with
`-ffp-contract=off`, so that no multiply-add is fused and the arithmetic is the strict IEEE arithmetic of the JVM;
`FP_FLAGS` overrides it.

Each line of the output is one album in one mode:

```
mode;maxWidth;maxHeight;minTile;shrinkFloor;spacing;devicePixelRatio;sizes;total size;rects
```

The albums are the cases of uise-desktop's own tests, and 300 random ones from a generator of `dump.cpp`'s own, so
that the file does not depend on the standard library.
