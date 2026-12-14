# Emoji (`:uise-emoji`)

A picker for writing emoji into a text and for reacting to a message. The module is apart from `:uise`, so that an
app without emoji takes neither the table nor its library.

A project that includes this one as a composite build substitutes it as it does `:uise`:

```kotlin
substitute(module("com.decfile.uise:uise-emoji")).using(project(":uise-emoji"))
```

## The two forms

```kotlin
val state = rememberUiseEmojiPickerState()
UiseEmojiPickerSheet(state, onPick = { insert(it.text) }, onDismiss = { open = false })
```

`UiseEmojiPickerSheet` is a bottom sheet with `UiseEmojiPanel` in it: a search field, a tab for each category and
the grid. Use the panel alone to put the picker elsewhere; it takes the height it is given.

The keyboard of the search field closes on the clear button, on a scroll, on a tap on an empty place and on its
search key. It stays open after a pick, so that several results can be picked.

The panel **stays open after a pick**, so that several emoji can be written in a row. When one is all that is wanted,
remove the sheet in `onPick`.

```kotlin
UiseReactionBar(
    reactions = uiseQuickReactions(recentIconIds, catalog),
    onPick = { state.pick(it); toggle(it.iconId!!) },
    onMore = { open = true },
    selected = ownIconIds,
)
```

`UiseReactionBar` is one row of reactions and a button for all others, to show over a message. Where it is shown is
up to the app. It has no state of its own: call `state.pick` for a reaction tapped in it, as the panel does by itself.
`uiseQuickReactions(emptyList(), catalog)` gives the seven basic reactions. The cells shrink on a narrow screen; the
bar is made for up to about nine.

## Writing and reacting offer different emoji

| `UiseEmojiSet` | What it offers | For |
|---|---|---|
| `All` (default) | every emoji, with skin tones, flags and joined sequences | a text |
| `Reactions` | the 1374 emoji of the icon pack, without skin tones | a reaction |

A reaction is sent as the id of an icon of a pack, not as a character, so that a client with its own art, as
[uise-desktop](https://github.com/evgeniums/uise-desktop), can draw it. `UiseEmoji.iconId` is that id and is set for
every emoji of the pack. `catalog.byIconId(id)` gives the emoji of a received reaction, and `catalog.byText(text)`
the emoji of a character.

## The catalog

`rememberUiseEmojiCatalog()` reads the table once per process, off the main thread, and leaves out what the device
cannot draw; it is null until then. `UiseEmojiCatalog.load(context)` gives every emoji of the table. Both offer
`categories`, `search`, `byIconId`, `byText` and `filtered`.

**What can be drawn** is what the system font has, and what EmojiCompat adds when the app has set it up
(`UiseSystemEmojiAvailability`). An emoji or a skin tone that cannot be drawn is not offered. Pass another
`UiseEmojiAvailability` to `rememberUiseEmojiCatalog` to decide differently.

**Search** finds the emoji that have, for every word of the query, a word that starts with it, in the name, the
keywords or the icon id. The common emoji come first. The names and keywords are **English only**.

## What the app keeps

`UiseEmojiPickerState` holds the recently used emoji (seven at most) and the skin tone chosen for each emoji. It
survives a recreation of the activity; keeping it between runs is up to the app:

```kotlin
val saved = state.toSnapshot()                                     // a string to store
val state = UiseEmojiPickerState.fromSnapshot(saved)               // and back
```

Keep **one state for writing and another for reacting**, so that reacting does not reorder what one writes with.

The row of recently used emoji holds the recent ones and then the basic reactions. It keeps still when an emoji of
the row is picked, so that a second tap on the same place picks the same emoji.

## Skin tones

A small triangle marks an emoji with skin tones. A long press offers them; the chosen one is remembered, and a tap
then picks it. An emoji with two people has the five tones for both, not the mixed pairs.

## The table

`tools/emoji/generate.py` writes it from the Unicode emoji list (version 18.0), the names and keywords of
[gemoji](https://github.com/github/gemoji) and the icon ids of uise-desktop; see
[tools/emoji](../tools/emoji/README.md). It is a text resource of about 106 KB, 32 KB in the APK. Reading it takes
about 0.15 s on an emulator, and finding out what can be drawn about 0.1 s more.

## Differences from the desktop picker

- The system's emoji font draws them, not an image pack.
- Skin tones, all flags and joined sequences are offered when writing.
- A tab jumps to its category.
- Emoji keep their size when the font scale of the device is larger.
- The collapsed row of reactions is a component of its own, and the full picker a bottom sheet.
