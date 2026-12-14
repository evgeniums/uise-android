# Design tokens

A uise component never contains a literal colour, font size, corner radius, spacing or animation timing.
It reads them from the closest `UiseTheme`:

```kotlin
UiseTheme(darkTheme = false) {
    val colors = UiseTheme.colors        // UiseColors
    val type = UiseTheme.typography      // UiseTypography
    val shapes = UiseTheme.shapes        // UiseShapes
    val spacing = UiseTheme.spacing      // UiseSpacing
    val motion = UiseTheme.motion        // UiseMotion
}
```

`UiseTheme` also sets up a Material 3 `MaterialTheme` from the same tokens, so Material components
(buttons, text fields, switches) match the uise ones without extra work.

## The tokens

| Token | What it holds |
|---|---|
| `UiseColors` | All Material 3 colour roles, plus `success`/`warning` (with containers), the `avatarPalette` and `onAvatar`, and the colours of chat bubbles (below). `isLight` selects the light or dark Material scheme. |
| `UiseTypography` | A `fontFamily` and the Material 3 type scale built on it. `message` and `caption` are the styles for chat text and time stamps. `message` is `bodyLarge` unless you pass another style, e.g. to size chat text on its own. |
| `UiseShapes` | Five corner radii (`extraSmall` 4 dp … `extraLarge` 28 dp). |
| `UiseSpacing` | A 4 dp grid: `xxs` 2, `xs` 4, `sm` 8, `md` 12, `lg` 16, `xl` 24, `xxl` 32, `xxxl` 48 dp. |
| `UiseMotion` | Durations (100 / 250 / 400 ms), the Material easing curves and ready-made specs `short()`, `medium()`, `enter()`, `exit()`. They collapse to zero duration when the user turned system animations off. |

## Chat bubble colours

Every one has a default that follows `isLight`, so a brand sets only what it wants to change.

| Token | Use | Light | Dark |
|---|---|---|---|
| `chatBackground` | behind the messages | `#CBDCE6` | `#1B1D21` |
| `bubbleIncoming` | received bubble | `#FFFFFF` | `#2D323B` |
| `bubbleOutgoing` | own bubble | `#DDF1FF` | `#2F4E69` |
| `bubbleSelected` | selected bubble | `#AEE2FF` | `#1B3A72` |
| `onBubble` | text | `#131416` | `#E9EAEC` |
| `onBubbleVariant` | reply text, file information, captions of a state | `#41464F` | `#C6CAD2` |
| `bubbleTimeIncoming` | time and status row, received | `#5A5F6E` | `#A8AFBB` |
| `bubbleTimeOutgoing` | time and status row, own | `#41607C` | `#B4D3EC` |
| `bubbleAccent` | reply bar and title, forward header, own reaction | `#2B648F` | `#8CC0EC` |
| `bubbleTint` | reply block, forward comment, reaction chip of a received bubble | black 5 % | white 8 % |
| `bubbleTintOutgoing` | the same blocks of an own bubble, and of a selected one | white 55 % | black 20 % |
| `statusRead` | read ticks | `#1565C0` | `#8FC4FF` |
| `link` | links | `#0F5CBA` | `#A9CDF7` |
| `mention` | mentions | `#7A3FBF` | `#E0C8FB` |
| `chatPill` | day separator, unread line, info lines | white 85 % | white 10 % |
| `senderPalette` | the names of senders in group chats (8) | | |

Every text colour reaches 4.5:1, and the read ticks 3:1, on each surface it can be on: the bubbles at rest and selected,
a tinted block inside them and, for the names of senders, the chat background (`UiseColorsContrastTest`).

## Colours derived from tokens

| Component | Colour | Mixed from |
|---|---|---|
| `UiseWaveformBar` | unplayed bars and the track | 72 % of the played colour (`primary`, or what the caller gives) over the background it lies on |

The unplayed bars reach 3:1 against the surface, a card and a message bubble in both default palettes
(`UiseColorsContrastTest`).

## Branding an app

A brand is a set of token values. Start from the defaults and replace what differs:

```kotlin
val brandLight = lightUiseColors().copy(
    primary = Color(0xFF006874),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF97F0FF),
    onPrimaryContainer = Color(0xFF001F24),
)
val brandDark = darkUiseColors().copy(/* the same roles, dark values */)

@Composable
fun BrandTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    UiseTheme(
        darkTheme = dark,
        colors = if (dark) brandDark else brandLight,
        typography = UiseTypography(fontFamily = BrandFontFamily),
        shapes = UiseShapes(medium = 8.dp),
        content = content,
    )
}
```

Rules that keep a brand usable:

- Every "on" colour must reach **4.5:1** contrast with its background (3:1 for `outline`). The default palettes are
  checked by `UiseColorsContrastTest`; copy that test for a brand palette.
- Every colour in `avatarPalette` must reach 4.5:1 with `onAvatar`.
- Change a *role* (for example `primary`), not a single component. If a component looks wrong with a brand,
  the component is missing a token: add one to uise instead of hard-coding a value in the app.

## Dynamic colour (Android 12+)

`UiseTheme(dynamicColor = true)` takes the Material roles from the wallpaper. The semantic roles
(`success`, `warning`), the avatar palette and the bubble colours still come from `colors`. A white-label app that must keep its brand
colours leaves this off.

## Font scale

Text sizes are in `sp` and follow the system font scale. Layouts must work at 200%: the screenshot tests run at
1.0 and 1.5, and the catalog has a font-scale slider up to 2.0. A glyph inside a fixed shape (the initials of
`UiseAvatar`) is the one deliberate exception; see the component's documentation.
