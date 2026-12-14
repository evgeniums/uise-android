# Image viewer (`:uise-image`)

A full-screen viewer of a sequence of pictures: zoom, swipe between them, a strip of thumbnails, actions, animated
pictures, and opening out of a thumbnail. The pictures load on demand through a loader the app gives. The module is
apart from `:uise`, so that an app without a viewer takes none of its dependencies.

A project that includes this one as a composite build substitutes it as it does `:uise`:

```kotlin
substitute(module("com.decfile.uise:uise-image")).using(project(":uise-image"))
```

## Use

```kotlin
var open by rememberSaveable { mutableStateOf<Int?>(null) }
val bounds = remember { HashMap<Int, Rect>() }

// The thumbnails remember where they are, for the opening and closing move.
Image(thumbnail, null, Modifier.onGloballyPositioned { bounds[key] = it.uiseScreenBounds() }.clickable { open = key })

open?.let { start ->
    key(start) {
        UiseImageViewerDialog(
            items = items,
            loader = loader,
            onDismissRequest = { open = null },
            state = rememberUiseImageViewerState(start),
            hasMoreBefore = window.first > 0,
            hasMoreAfter = window.last < total - 1,
            onLoadMore = { direction -> requestMore(direction) },
            firstPosition = window.first.toLong(),
            totalCount = total.toLong(),
            actions = { item -> listOf(UiseViewerAction(R.drawable.uise_ic_share_3, "Share") { share(it) }) },
            originBounds = { bounds[it] },
        )
    }
}
```

- `UiseImageViewerDialog` shows the viewer in a window of its own over the whole screen, edge to edge. It hides the
  system bars once the viewer has opened, and a swipe from an edge shows them for a moment. They come back as it
  starts to close. The screen behind moves when the bars do, so this happens only while the backdrop covers it.
- `UiseImageViewer` is the same viewer as a composable, for an app that places it itself.
- `onDismiss`/`onDismissRequest` is called after the closing animation. The caller then stops showing the viewer.
- The catalog's "Image viewer" screen shows all of it: a huge picture, a GIF, a small picture, a slow and a failing
  loader, a window of 200 positions that grows on request, and the strip and enlarging options.

## Items

`UiseViewerItem(key, width, height, placeholder, title, subtitle, caption, groupId)`

- `key` names the **place in the sequence**, not the picture: the same picture twice is two keys. It is saved with
  the state, so it must be a type that a `Bundle` holds (a number, a string).
- `width` and `height` are the size of the picture as it is shown, after EXIF rotation. The viewer lays the page out
  at this size from the start.
- `placeholder` is a small picture that is already at hand, such as the thumbnail in the chat. It is drawn at
  `width` × `height`, so the picture does not jump when the full one arrives. A picture of another shape fills that
  rectangle and is cut, never stretched.
- `title` and `subtitle` are the top bar (a sender and a time, already formatted). `caption` is under the picture.
  They are laid out in the direction of their own text, so a Latin name reads right in an RTL interface.
- `groupId` makes an album for the strip.

## The loader

```kotlin
fun interface UiseImageLoader {
    fun load(item: UiseViewerItem, userRetry: Boolean): Flow<UiseImageLoad>
}
```

- The flow is collected while the item is within **two pages** of the one on screen, and cancelled when it is not.
  At most five pictures are held at a time. While the viewer opens, only the picture that opens is asked for; the
  others are asked once it has opened, so that their work does not slow the opening down.
- A spinner shows only when a load has taken 300 ms, and not while the viewer opens or closes. A picture that loads
  quickly shows none; one still loading when the viewer has opened shows it at once.
- It reports `Progress(fraction)` (null when the fraction is not known), then one or more `Ready(content, isFinal)`,
  or `Failed(message)`. A `Ready` that is not final is shown and replaced by the next one. The user's zoom is kept.
- A flow that ends without a final `Ready`, or throws, is a failure. A failure shows the message and a Retry button.
- `userRetry` is true **only** after the user taps Retry, never for an automatic call. A loader can use it to pass
  limits it keeps for automatic loads.
- The flow is collected on the main thread. Do the work in `flowOn(Dispatchers.IO)` or in suspending calls.

`UiseImageContent` is what a `Ready` carries:

| Content | How it is shown |
|---|---|
| `Bytes`, `File`, `Uri` of a JPEG, PNG or WebP (HEIF on Android 9+) | cut into tiles: a preview of at most 1536 px on its longer side, and only the visible part at full resolution when zoomed. A picture of any size fits in memory. |
| `Bytes`, `File`, `Uri` of a GIF or animated WebP | played on Android 9+, with a Play/Pause button; the first frame before Android 9. It plays only while it is on screen. |
| anything else that decodes | decoded whole, at most 4096 px on its longer side |
| `Bitmap` | drawn at the item's size |

The format is read from the first bytes, not from a file name or MIME type.

## Paging

The caller owns the list. The viewer shows what it is given and asks for more:

- When the picture on screen is within **6** of an end that `hasMoreBefore`/`hasMoreAfter` says has more,
  `onLoadMore(direction)` is called. It is called **once** for that end, until the item at that end changes; after
  **10 seconds** without a change it is called again, so a request that was lost is made again.
- An end that has more shows a loading page. A user who swipes onto it waits there, and moves on by one picture when
  the items arrive. If the caller then says there are no more, the viewer goes back.
- Items added before the one on screen do not move it: pages are keyed by `key`.
- The caller may drop items far from the one on screen to bound the list. Keep the one on screen and at least two on
  each side of it.
- `firstPosition` is the place of the first item in the whole sequence, from 0. With `totalCount` the top bar shows
  "12 of 40"; without it there is no counter, rather than one that counts only the loaded items.

## Touch

| Gesture | What it does |
|---|---|
| swipe left or right | the next or previous picture, at fit zoom; when zoomed, the picture pans and the page changes at its edge |
| pinch | zoom up to 8 times the fit |
| double tap | at fit, zoom to fill the screen (at least 2.5 times) around the tap; otherwise back to fit |
| tap | show or hide the bars |
| swipe up or down at fit | close, with the picture flying off; a short drag springs back |
| Back, the close button | close |

- A small picture is enlarged to fit the screen. Pass `upscaleSmallImages = false` to show it at most at its own
  size.
- The rotate button turns the picture a quarter counterclockwise and fits it again. Zoom and rotation are reset when
  the user goes to another picture.
- The bottom bar holds Play/Pause, rotate and the first three `actions`. The others are in the menu of the top bar.

What differs from a desktop viewer, and why:

- There are no zoom buttons and no keyboard. Pinch and double tap do it.
- A double tap zooms. On a desktop it toggles full screen, which has no meaning here.
- A small picture is enlarged: at the density of a phone, a picture at 1:1 is tiny.
- The bars do not hide by themselves. On a desktop they hide when the mouse rests; here a tap does it.
- A turn fits the picture again, so a turned panorama is not left half outside the screen.
- There is no flip.

## The strip

- `stripScope = Album` (default): the items around the current one that share its `groupId`. An item without one
  has no strip.
- `Continuous`: up to 12 items on each side. `None`: no strip.
- The thumbnails are the items' `placeholder`. The strip never calls the loader.
- A tap shows that picture.

## Opening and closing

When `originBounds(key)` gives the bounds of the thumbnail on screen, the picture grows out of it: it starts cut to
the thumbnail's rectangle and ends fitted, while the black backdrop fades in. Closing shrinks it back into the
thumbnail of the picture on screen at that moment.

- `uiseScreenBounds()` on the thumbnail's `LayoutCoordinates` gives the bounds in the form wanted.
- Give null for a thumbnail that is not laid out, such as one a lazy list has dropped: its last bounds are stale.
  For a thumbnail that is off screen, the viewer fades in place, as it does with no bounds.
- With animations off (`UiseTheme.motion`, or the system's animator scale at 0) it opens and closes at once.

## State

`rememberUiseImageViewerState(initialKey)` survives a configuration change and process death:

- `currentKey`, the picture on screen;
- `controlsVisible`, which the caller may set too;
- `rotation`, in degrees clockwise, and `rotate()`;
- `playing`, for animated pictures;
- `select(key)`, which shows another picture.

## Telephoto

Zoom, tiles and the flick to close come from [Telephoto](https://github.com/saket/telephoto) (Apache 2.0) 0.19.0:
`zoomable`, `sub-sampling-image` and `flick`. Its types are not part of this module's API, so it can be replaced or
upgraded without changing the callers. `flick` is marked experimental by Telephoto; the viewer opts in inside the
module.

It was chosen because it does what the viewer needs: tiled decoding of huge pictures, pan and zoom that hand over to
a pager at the edges, and a gesture to close. It brings [Okio](https://github.com/square/okio) (Apache 2.0) and
does not change the Compose or coroutines versions of the project.
