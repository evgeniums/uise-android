# Image albums

The images of one message as tiles: `uiseAlbumLayout` computes the tiles, `UiseAlbum` places content in them.

```kotlin
UiseAlbum(sizes = images.map { UiseAlbumSize(it.width, it.height) }, maxVisible = 10) { index ->
    AsyncImage(images[index].url, contentDescription = null, contentScale = ContentScale.Crop)
}
```

- `sizes` are the pixel sizes of the images, in the order of the message. `UiseAlbumSize.Unknown` (not loaded yet)
  is laid out as a square.
- The album is as wide as the constraints allow and no taller than `maxHeight` (420 dp by default). It can come out
  smaller, and it then reports its own size.
- Tiles are `spacing` apart (2 dp) and clipped to `shape` (`UiseTheme.shapes.smallShape`, 8 dp corners).
- With more images than `maxVisible`, the last tile shown is darkened and says how many are hidden ("+4"); a screen
  reader hears "4 more images".
- Content should fill its tile and crop (`ContentScale.Crop`).
- In a right-to-left layout the album is mirrored: the first image is at the top right.

## The two modes

| `UiseAlbumLayoutMode` | What it does |
|---|---|
| `Wide` (default) | Every tile has the aspect ratio of its image, to within a pixel: nothing is cropped. The album is a tree of side by side and stacked splits, chosen by a cost: no tile under `minTile`, the width used, a large area, small images in smaller tiles, plain rows and columns before nested ones. |
| `Presets` | Templates for one to four images, a search over rows for more. Ratios are clamped to 0.6–1.7, so extreme images are cropped. Its tunables are in `UiseAlbumPresetConfig`. |

In both modes the tiles fill the album with no gaps but the seams, the budgets hold, the order of the message is kept
(a later image is to the right of or below an earlier one) and the same input always gives the same tiles. An album
of nothing but small images is shown at their own size, but no tile below `shrinkFloor`.

## Units

`uiseAlbumLayout` works in one unit of the caller's choice. `UiseAlbum` runs it in dp, with the screen density as
the image pixels per dp, and converts the edges to pixels.

## The same tiles as uise-desktop

Both modes are ports of uise-desktop's album layout, and `AlbumDesktopReferenceTest` checks that they give the same
rectangles for 766 albums. The reference comes from the desktop sources:

```sh
tools/album-reference/generate.sh <uise-desktop directory>
```

See [tools/album-reference](../tools/album-reference/README.md). Where two structures cost exactly the same, the
last bit of a floating-point result decides, and the desktop itself differs between processors with and without
fused multiply-add. The port follows the result without it; the test allows a few albums one unit off.

## Speed

Mean time of one layout, after warm-up:

| Device | Build | 10 images | 20 images |
|---|---|---|---|
| Mid-range phone (Exynos 1580) | release | 0.75 ms | 2.5 ms |
| Mid-range phone (Exynos 1580) | debug | 3.7 ms | 8.2 ms |
| arm64 emulator on a laptop | release | 0.3 ms | 0.9 ms |

The preset mode stays under 1 ms. The first layout of a process runs before the code is compiled and took 11 ms for
10 images on the phone in release. A debug build is slower because ART computes logarithms the slow way when the app
is debuggable. `AlbumLayoutTimingDeviceTest` checks that both counts stay within a frame. `UiseAlbum` keeps the last
layout and runs it again only when the sizes, the budget or the options change.
