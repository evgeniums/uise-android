# QR codes (`:uise-qr`)

Drawing QR codes and reading them with the camera or from an image. The module is apart from `:uise`, so that an app
without QR codes takes neither its libraries nor the camera permission.

A project that includes this one as a composite build substitutes it as it does `:uise`:

```kotlin
substitute(module("com.decfile.uise:uise-qr")).using(project(":uise-qr"))
```

## Drawing

```kotlin
UiseQrCode("https://example.com/", Modifier.size(240.dp))
UiseQrCode(bytes, ecc = UiseQrEcc.Quartile, quietZone = 4, tooLong = { Text("Save it as a file instead") })
```

- Black modules on a white plate, **in the dark theme too**: many scanners cannot read an inverted code.
- A string is encoded as its UTF-8 bytes, in byte mode and without a character set declaration.
- `uiseQrEncode` gives the modules without drawing them, and `UiseQrMatrix.toBitmap` an image to share or save.

Byte-mode capacity of the largest symbol (version 40):

| `UiseQrEcc` | Bytes |
|---|---|
| `Low` | 2953 |
| `Medium` (default) | 2331 |
| `Quartile` | 1663 |
| `High` | 1273 |

Longer data is never an exception: `uiseQrEncode` returns `TooLong`, and `UiseQrCode` shows its `tooLong` slot.

A code of more than a few hundred bytes is dense. Show it as large as the screen allows.

## Scanning

```kotlin
val scanner = rememberUiseQrScannerState()
UiseQrScanner(onResult = { result -> use(result.bytes) }, Modifier.fillMaxSize(), state = scanner)
```

- Use `result.bytes` for binary data; `result.text` is for text.
- After a result the scanner pauses, with the camera off. `scanner.resume()` scans again. Resume when the user is
  ready: a code still in front of the camera is delivered again at once.
- `scanner.active = false` keeps the camera off.
- The scanner asks for the camera permission itself and shows what to do when it is refused.
- It needs a bounded size; do not place it in a scrolling column without giving it a height.
- `UiseQrScannerLayout` is the same looks without camera or permission, for previews and tests.
- `uiseDecodeQrFromImage(context, uri)` reads an image file, for example one opened with the app.

The module's manifest declares `android.permission.CAMERA` and marks the camera as not required. An app that declares
the camera permission must also hold it to use `MediaStore.ACTION_IMAGE_CAPTURE`.

## The decoder

`UiseZxingCppQrDecoder` is the default. It uses [zxing-cpp](https://github.com/zxing-cpp/zxing-cpp) (C++, Apache 2.0)
through its Android package, about 0.8 MB of native code per ABI. Where the native library cannot be loaded (on the JVM
in unit tests, or in an app built without it for the device's ABI), it reads with `UiseZxingQrDecoder`, which uses
[ZXing](https://github.com/zxing/zxing) (Java, Apache 2.0). Its `isNative` says which one reads.

| Decoder | For | Against |
|---|---|---|
| zxing-cpp (default) | reads dense codes in camera frames, fast, open source | native code per ABI, no JVM tests |
| ZXing Java (fallback) | pure Java, runs in JVM tests | misses most dense codes in camera frames |
| ML Kit, unbundled | strong detection, small app | needs Google Play services |
| ML Kit, bundled | strong detection | closed source under Google's terms, a model of some MB per ABI, no JVM tests |

What was measured:

- Simulated camera frames of a code of 1872 bytes (version 37), 1920x1080, turned up to 6 degrees, tilted by 3%,
  grey blacks and whites, blur and noise, 20 frames per size. At 2.5, 3, 3.5, 4 and 5 pixels per module zxing-cpp read
  20 of 20 each time; ZXing Java read 2, 12, 14, 14 and 14. With a blur of 1 to 1.6 pixels, zxing-cpp read 11 of 20
  at 3 pixels per module and 2 at 2.5, ZXing Java 3 and 0.
- On a device (the instrumented tests): codes of 1881 to 2331 bytes drawn at 2.8 pixels per module and turned, in a
  1080p frame: zxing-cpp read 10 of 10, ZXing Java 3 of 10.
- Time on a mid-range phone: 4 ms for a 1080p frame, 12 to 17 ms for a 4K frame.
- ZXing Java misses a few percent even of **upright, clean** images; it makes a second pass for images that hold
  nothing but a code.

The camera asks for 4K analysis frames (it takes the next lower size where there are none): a dense code on a laptop
screen seen from a hand's length gets about 3 pixels per module at 1080p, too few with a camera's blur, and twice that
at 4K.

The native decoder's tests run on a device or an emulator: `./gradlew :uise-qr:connectedDebugAndroidTest`.

To use another decoder, implement `UiseQrDecoder` (a grey image in, a result and the corners of the code out) and give
it to `UiseQrScanner` and `uiseDecodeQrFromImage`.
