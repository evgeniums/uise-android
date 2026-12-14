# uise-android

Reusable UI building blocks for Android apps, written in Jetpack Compose on top of Material 3.
Licensed under the [Apache License 2.0](LICENSE).

uise is built for white-label apps: a component takes every colour, type size, corner radius,
spacing step and animation timing from **design tokens**, so one app can ship several brands
without forking components. See [docs/tokens.md](docs/tokens.md).

## Modules

| Module | What it is |
|---|---|
| `:uise` | The library: `UiseTheme`, the tokens, the icons and the components (see below). |
| `:uise-qr` | QR codes: drawing and reading them. A module of its own, so that an app without QR codes takes none of its dependencies. |
| `:uise-markdown` | Message text in markdown or plain, with links and large emoji. A module of its own, for its parser libraries. |
| `:uise-editor` | A rich-text field that writes markdown, and its formatting toolbar. A module of its own, as it depends on `:uise-markdown`. |
| `:uise-image` | The full-screen image viewer and the image cropper, the viewer on [Telephoto](https://github.com/saket/telephoto). A module of its own for the same reason. |
| `:uise-emoji` | Emoji: a picker and a reaction bar. A module of its own, for the same reason. |
| `:uise-attach` | Picking files with the system's pickers and camera, and checking them before they are sent. |
| `:uise-voice` | Recording a voice message: the microphone button with its hold, lock and cancel gestures, and the recorder panel. A module of its own, so that an app without voice messages takes none of it. |
| `:catalog` | A gallery app. Components are prototyped and reviewed here, with controls for light/dark, font scale, palette and dynamic colour. |
| `build-logic/` | Gradle convention plugins (`uise.android.library`, `uise.android.application`, `uise.compose`, `uise.spotless`). |

## Components

| Component | What it is |
|---|---|
| `UiseAlbum` | the images of a message as tiles, with "+N" when not all are shown; the tiles alone from `uiseAlbumLayout`; see [docs/album.md](docs/album.md) |
| `UiseAttachFlow`, `UiseAttachSheet`, `UiseSendFilesScreen` (`:uise-attach`) | a sheet with the photo picker, document picker and camera, then the screen shown before sending: previews, rename, remove, edit, send options and a comment; see [docs/attach.md](docs/attach.md) |
| `UiseAvatar` | initials or image, with a presence dot |
| `UiseAvatarStack` | overlapping avatars with a count, as one button |
| `UiseBadge` | a count; abbreviated from a thousand on ("1.2K", "3.4M"), also as the function `uiseCountText` |
| `UiseCalendar`, `UiseCalendarSheet` | a calendar that picks one day or a range of days, with tabs, in a bottom sheet; see [docs/calendar.md](docs/calendar.md) |
| `UiseCallBar` | the bar of a running call, under or behind the status bar |
| `UiseEmojiPanel`, `UiseEmojiPickerSheet` (`:uise-emoji`) | emoji by category and search, with recently used ones and skin tones; see [docs/emoji.md](docs/emoji.md) |
| `UiseIcon` | a one-colour icon |
| `UiseLetterIndex` | a column of letters to jump through a sorted list |
| `UiseListRow`, `UiseSectionHeader` | rows of a list and the headers between them |
| `UiseMarkdownText` (`:uise-markdown`) | message text in markdown or plain, with links to tap and one to three emoji shown large; see [docs/markdown.md](docs/markdown.md) |
| `UiseNoticeCard` | a notice with an action and a dismissal |
| `UiseSearchField` | a pill-shaped search field |
| `UiseVoiceComposer` (`:uise-voice`) | a composer that records voice messages: hold the microphone, slide to lock or cancel; pause, listen, cut and comment; see [docs/voice-recorder.md](docs/voice-recorder.md) |
| `UiseWaveformBar` | the waveform of a recording, or a plain line: played and unplayed parts, seek by tap and drag, and two handles that crop |
| `UiseAudioPlayerBar` | the bar of what is playing: title, play and pause, position, waveform or line, duration, speed and close. It plays nothing |
| `UiseImageCropper`, `UiseImageCropperDialog` (`:uise-image`) | a screen that places a picture under a circular or rectangular mask and cuts it at a given size; see [docs/imagecropper.md](docs/imagecropper.md) |
| `UiseImageViewer`, `UiseImageViewerDialog` (`:uise-image`) | a full-screen viewer of pictures that load on demand: zoom, swipe, a strip of thumbnails, actions, animated pictures, opening out of a thumbnail; see [docs/imageviewer.md](docs/imageviewer.md) |
| `UiseReactionBar` (`:uise-emoji`) | a row of reactions with a button for more |
| `UiseRichTextField`, `UiseRichTextToolbar`, `UiseLinkDialog` (`:uise-editor`) | a text field that formats as you type and writes markdown, its toolbar with a ⋯ grid, and a link dialog; see [docs/editor.md](docs/editor.md) |
| `UiseQrCode` (`:uise-qr`) | a string or bytes as a QR code, black on white in every theme |
| `UiseQrScanner` (`:uise-qr`) | the camera with a viewfinder, torch and permission handling, or a code read from an image; see [docs/qrcode.md](docs/qrcode.md) |

## Icons

The icons are [Tabler Icons](https://tabler.io/icons), converted to vector drawables named `R.drawable.uise_ic_<name>`
(filled ones `uise_ic_<name>_filled`); `uiseIconEntries` lists them all. To add one, put its name into
`tools/tabler/icons.txt` and run the converter, see [tools/tabler](tools/tabler/README.md).

## Requirements

- Android Studio (current stable) with the Android SDK platform **android-37.1** (the current AndroidX releases need it as `compileSdk`).
- JDK 17 or newer (the JetBrains runtime bundled with Android Studio is fine).
- `minSdk` 24. Targets 36.

Open the folder in Android Studio, or use the wrapper: `./gradlew ...`. If Gradle cannot find the SDK,
Android Studio creates `local.properties` for you, or set `ANDROID_HOME`.

## Everyday commands

```sh
./gradlew :uise:testDebugUnitTest      # unit tests: tokens, contrast, component logic
./gradlew :uise:recordRoborazziDebug   # (re)write the golden screenshots in uise/src/test/snapshots
./gradlew :uise:verifyRoborazziDebug   # fail if a component no longer matches its golden screenshot
./gradlew :uise:connectedDebugAndroidTest  # timing of the album layout on a device or emulator
./gradlew :catalog:installDebug        # install the catalog on a device or emulator
./gradlew spotlessCheck                # every Kotlin and Gradle file must carry the licence header
./gradlew spotlessApply                # add or fix the headers
```

Golden screenshots are committed. When a component is changed on purpose, run `recordRoborazziDebug`
and review the changed PNGs in the diff.

## Adding a component

1. Put it in `uise/src/main/kotlin/com/decfile/uise/components/`. Take colours, type, shapes, spacing and
   motion from `UiseTheme.*`; never use literal colours or `dp`/`ms` numbers that belong to a token.
2. Add a `...Gallery` composable that shows **every state** (sizes, empty, long text, error, disabled), with
   `@PreviewLightDark` and `@PreviewFontScale` previews. It is what the previews and the screenshot test use.
3. Add a screenshot test (light/dark × font scale 1.0 and 1.5) and unit tests for any logic.
4. Add an entry and a screen to the catalog.
5. Strings the component needs go to `uise/src/main/res/values/strings.xml`; the consuming app translates them.

Every source file starts with the licence header in `config/license-header.txt` (`./gradlew spotlessApply` adds it).
