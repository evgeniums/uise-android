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

`UiseZxingQrDecoder` uses [ZXing](https://github.com/zxing/zxing) (Java, Apache 2.0):

| Decoder | For | Against |
|---|---|---|
| ZXing Java (used) | pure Java, no Google Play services, runs in JVM tests | misses some dense, turned or tilted codes |
| ML Kit, unbundled | strong detection, small app | needs Google Play services |
| ML Kit, bundled | strong detection | closed source under Google's terms, a model of some MB per ABI, no JVM tests |
| zxing-cpp Android wrapper | faster and better on dense codes, open source | native code per ABI, no JVM tests |

What was measured, with codes of random bytes and images made by the tests:

- The search for the finder patterns misses a few percent of **upright, clean** images. A second pass for images that
  hold nothing but a code reads them.
- A code turned by 3 degrees and tilted by 4% is harder. Of 40 single images, after trying several sizes, 36 were read
  at 400 bytes, 29 at 900, 24 at 1700 and 31 at 2331. A camera sends many different frames, so it does better than a
  single image; how much better was not measured.

To use another decoder, implement `UiseQrDecoder` (a grey image in, a result and the corners of the code out) and give
it to `UiseQrScanner` and `uiseDecodeQrFromImage`.
