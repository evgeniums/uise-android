# Image cropper (`:uise-image`)

A screen on which the user places a picture under a fixed mask and takes the part under it, for an avatar or a
cover. It is part of the module of the [image viewer](imageviewer.md) and takes the same
`UiseImageContent` as the source of a picture.

## Use

```kotlin
var picked by rememberSaveable { mutableStateOf<Uri?>(null) }

picked?.let { uri ->
    UiseImageCropperDialog(
        content = remember(uri) { UiseImageContent.Uri(uri) },
        outputSize = IntSize(2048, 2048),
        shape = UiseCropShape.Circle,
        allowUpscale = false,
        onResult = { result ->
            picked = null
            when (result) {
                is UiseCropResult.Cropped -> upload(result.encode(Bitmap.CompressFormat.PNG))
                is UiseCropResult.Failed -> showError(result.reason)
                UiseCropResult.Cancelled -> Unit
            }
        },
    )
}
```

- `UiseImageCropperDialog` shows the screen in a window of its own, over the whole screen. `UiseImageCropper` is
  the same screen as a composable, for an app that places it itself.
- `onResult` is called when the user takes the picture or leaves. The caller then stops showing the screen.
- **Keep the same `content` while the screen is shown.** A new instance is read again. `File` and `Uri` compare
  by value; `Bytes` and `Bitmap` should be held in `remember`.
- The caller keeps the right to read a `content:` URI while the screen is shown.

## Parameters

| Parameter | What it does |
|---|---|
| `outputSize` | the size of the picture that comes out. Its ratio is the ratio of the mask. |
| `shape` | `Circle` (the default) or `Rectangle`. A circle needs a square output. |
| `allowUpscale` | with `false`, the output is never larger than the part it is cut from, and keeps the ratio of `outputSize`. The default is `true`: the output always has exactly `outputSize`. |
| `title` | the title of the top bar; "Move and scale" by default. |
| `state` | see below. |

## The result

| Result | When |
|---|---|
| `Cropped(bitmap)` | Done. An `ARGB_8888` bitmap, upright, with the transparency of the source. |
| `Cancelled` | Cancel, the cross, or Back. |
| `Failed(Unreadable)` | the source could not be opened or is not a picture. The screen says so first; the result comes when the user closes it. |
| `Failed(OutOfMemory)`, `Failed(Io)` | the picture could not be cut. The screen does not say anything; the app shows its own message. |

`Cropped.encode(format, quality)` writes the bitmap as an image file. No EXIF data is written, so nothing of the
source's place, camera or time goes with it.

**A circle is a preview.** The picture that comes out of a circular mask is the square around it, not masked, so
that it can be written as JPEG and clipped where it is shown.

## Touch

| Gesture | What it does |
|---|---|
| drag | moves the picture, never so far that the mask leaves it |
| pinch | zooms about the fingers, from covering the mask to 8 times that |
| double tap | 2 times closer around the tap; when zoomed, back to covering |
| Rotate | a quarter counterclockwise; the same part stays in the middle |
| Reset | as at the start |

A screen reader offers Zoom in, Zoom out and Reset as actions of the picture. Rotate, Reset and the double tap
move with `UiseTheme.motion`, and at once when animations are off.

When the screen is wider than it is high, the buttons share one row.

## State

`rememberUiseCropState()` survives a configuration change and process death. It keeps the turns, the zoom and the
point of the picture at the middle of the mask, none of which depend on the size of the screen. It offers
`rotation`, `zoom`, `rotate()` and `reset()`.

## Large pictures and memory

- The screen shows a copy of at most 2048 pixels on its longer side.
- The output is cut from the source, not from that copy. A JPEG, PNG or WebP is decoded only where the mask is,
  band by band, so a picture of any size can be cut: the memory needed is that of the output and one band.
- Other formats (HEIF, GIF, BMP and so on) are decoded whole, at most 4096 pixels on the longer side, and cut from
  that. A HEIF larger than 4096 pixels therefore loses some detail when zoomed far in. A GIF gives its first frame.
- When the picture is zoomed past what the shown copy holds, the part under the mask is decoded again from the
  source as soon as the picture rests, at the resolution of the screen. It takes at most the memory of a bitmap of
  the mask's size, and the next movement drops it.
- The EXIF orientation of the source is applied.

## What is left out

Compared with a desktop image editor there is no flip, no frame that can be resized, no free ratio and no drawing.
