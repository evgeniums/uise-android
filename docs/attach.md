# Attach and send files (`:uise-attach`)

How a user picks files and checks them before they are sent: a bottom sheet with the system's photo picker,
document picker and camera, then a full-screen list to rename, remove or edit the items, choose how to send them
and add a comment. The module sends nothing. It hands the items, the choices and the comment to the app.

## Use

```kotlin
val controller =
    rememberUiseAttachController(
        options = UiseSendOptions(groupItems = true),   // the first values, e.g. what was remembered
        limits = UiseSendLimits(maxItems = 10),
        camera = UiseCameraTarget("${context.packageName}.files"),
    )

IconButton(onClick = { controller.openSheet(comment = typed) }) { /* paperclip */ }

UiseAttachFlow(
    controller = controller,
    onResult = { result ->
        when (result) {
            is UiseSendFilesResult.Send -> send(result.items, result.options, result.comment)
            is UiseSendFilesResult.Cancel -> typed = result.comment
        }
    },
    onEditImage = { item -> editor.open(item) },   // then controller.replaceImage(item.key, edited)
)
```

- Keep `UiseAttachFlow` in the composition for as long as files may be asked for, not only while something is
  open: the results of the pickers and the camera come back to it, also after a rotation or after the process was
  killed behind them.
- Items that no picker produced (shared by another app, pasted) go in with `controller.open(items, comment)`.
  Make them with `readUiseAttachItem(context, uri)`. It reads any `file:` URI the app can read, private files
  included, so do not pass on a `file:` URI that another app gave.
- A screen can also be built from the parts: `UiseSendFilesScreen` or `UiseSendFilesDialog` with
  `rememberUiseSendFilesState`, `UiseAttachSheet`, and `rememberUiseAttachPickers`.
- `UiseAttachSheet` does not ride the keyboard: its `contentWindowInsets` defaults to
  `UiseAttachSheetDefaults.windowInsets` (system bars and display cutout, top and bottom), where the M3 default also
  holds the keyboard. A page that opens the sheet with the keyboard up should hold the keyboard's room itself; pass
  `{ BottomSheetDefaults.modalWindowInsets }` to get the M3 behaviour back.

## What is shown

- An image is a photo, with a large preview, when it can be decoded, its type is not in
  `nonImageMimeTypes` and its longer side is at most `maxImageAspectRatio` times the shorter one. Everything else
  is a file row. "Send as documents" turns every photo into a row.
- "Edit image" is offered for every image, shown as a photo or not, when `onEditImage` is given.
- The title, and which options appear, follow from the items.
- More items than `maxItems` in one addition are refused whole, with a message.
- A comment longer than `maxCommentLength` is cut. To move typed text into the comment without losing any of it,
  compare its length with the limit first.
- A suggestion list (mentions, for example) goes into `commentSuggestions`; it reads and writes
  `UiseSendFilesState.comment`.

## The camera

The camera app writes into a file of the app, so the app declares a `FileProvider` whose paths cover
`cacheDir/uise-attach/` (or the directory given to `UiseCameraTarget`):

```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.files"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/file_paths" />
</provider>
```

```xml
<paths>
    <cache-path name="attach" path="uise-attach/" />
</paths>
```

The module declares no permission. An app that declares `CAMERA` for another purpose must hold it to start a
camera app, so the flow asks for it then, and says so when it is refused. Without a `UiseCameraTarget` no camera
is offered.

## Access to what was picked

- The pickers' URIs are kept readable with a persisted grant, so the list outlives the process.
- A cancelled send, a removed item and an edited one give their grant up, and camera shots among them are deleted.
- **After `Send` the items belong to the app.** Copy their content, then call
  `uiseReleaseAttachAccess(context, items)`: it releases the grants and deletes the camera files, so calling it
  before the copy loses the shots.
- Files an image editor wrote are the app's to delete. A cancelled send does not report them, so keep them where
  the app cleans up on its own.

## Names

The system's Photo Picker may give a number of its own, such as `1000000027.mp4`, instead of the name the file
had (Android 14 does). The document picker gives the real name. The user can rename any item.
