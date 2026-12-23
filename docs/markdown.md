# Message text (`:uise-markdown`)

Message text, written in markdown or plain, with links you can tap. A message of one to three emoji is shown large,
without a bubble. The module is apart from `:uise`, so that an app that shows no formatted text takes none of its
libraries.

A project that includes this one as a composite build substitutes it as it does `:uise`:

```kotlin
substitute(module("com.decfile.uise:uise-markdown")).using(project(":uise-markdown"))
```

## Showing a message

```kotlin
UiseMarkdownText(message.text, onLinkClick = { url -> open(url) })
UiseMarkdownText(message.text, onLinkClick = ::open, format = UiseTextFormat.Plain)
```

- The text takes the width it needs, up to the width it is given, so a bubble around it stays narrow for a short
  message. Do not wrap it in `width(IntrinsicSize.Max)`: a long line has an intrinsic width that Compose cannot hold,
  and it crashes.
- Colours follow `LocalContentColor`, so the same text reads on the bubbles of both sides and in both themes. Links take
  the theme's `primary`.
- A long press outside a link reaches the parent: put the message menu on the bubble.
- A long press on a link does not reach the parent: Compose opens the link when the finger is lifted. To give links a
  menu, pass `onLinkLongClick`: a long press on a link then calls it with the URL, with the vibration of a long press,
  and the link does not open. A text drawn by the app itself, from `UiseInlineText.toAnnotatedString`, gets the same with
  `Modifier.uiseLinkLongClick(layout, onLongClick)`, where `layout` returns the latest result of its `onTextLayout`.
- A code block has a copy button. By default it copies to the clipboard; `onCopyCode` replaces that, to show a toast
  for example.
- The direction of each paragraph follows its first letter, so Hebrew in an English app (or the other way round) is
  laid out right to left. Code is always left to right.

For a list, parse off the main thread and keep the result: a message at the size limit takes about 170 ms on an
emulator. The parse is pure Kotlin:

```kotlin
val document = uiseParseMarkdown(text, UiseTextFormat.Markdown, options)
UiseMarkdownText(document, onLinkClick = ::open)
```

`document.isEmojiOnly` says that the message is drawn large and without a bubble. Pass `largeEmoji = false` to keep it
small. `document.plainText()` is the text without its markup, for a reply preview or a notification.

## Links

Every link goes through `UiseMarkdownOptions.allowedLinkSchemes`. A link with another scheme stays plain text. That
applies to links written in markdown, to links found in the text and to images. The default is `http`, `https`,
`mailto`, `ftp`, `ftps` and `tel`.

The component finds links in the text with `findLinks`, which defaults to `uiseFindLinks`. It finds URLs,
`www.` addresses (opened as `https://`) and email addresses (opened as `mailto:`). It finds none in inline code or in
a code block. An app adds its own links, mentions for example, by putting its scheme on the list and composing the
finder:

```kotlin
val options = UiseMarkdownOptions(
    allowedLinkSchemes = UiseDefaultLinkSchemes + "app-mention",
    findLinks = { text -> uiseFindLinks(text) + findMentions(text) }, // UiseTextLink(start, end, "app-mention:...")
)
val style = UiseMarkdownDefaults.style().copy(
    linkStyle = { url -> if (url.startsWith("app-mention:")) SpanStyle(fontWeight = FontWeight.Medium) else null },
)
```

`onLinkClick` gets the URL as it is. What a scheme does is the app's decision. Remember the options and the style
(`remember` or a top-level value): new options parse the text again.

## What is drawn

| Markdown | Drawn as |
|---|---|
| Paragraph | text; a line break in the source is a line break, as in a chat |
| `#` ... `######` | bold; the first level 1.5 times as large, the second 1.2 times |
| `**bold**`, `*italic*`, `~~struck~~` | as written |
| `_text_`, `__text__` | **underlined**, as on the desktop (not italic) |
| `` `code` `` | monospace on a faint background |
| Code block | monospace on a faint slab, under a strip with the language, Copy and Expand; coloured when the language is named; lines are not wrapped, the block scrolls sideways |
| `>` quote | a bar on the start side and dimmed text; quotes nest |
| Lists | bullets by level, or numbers from the first one; `- [ ]` and `- [x]` add ☐ and ☒ |
| Table | a grid with a tinted bold header, under a strip with Copy and Expand; see [Tables](#tables) |
| `---` | a divider |
| Link | coloured, not underlined |
| Image | never loaded: its alt text, a link to the image when the scheme is allowed |
| HTML | shown as it was written |

The plain format shows the text as it is and finds links in it. A link of more than 64 characters is shortened in the
middle for display; the tap still opens the whole address.

### Large emoji

A message of one to three emoji and spaces, on one line, is shown at 64 dp, in either format and at every font scale.
`**👍**` counts; a list, a heading, a quote or a link of emoji does not, so that the link can be tapped. The emoji
are those of the desktop's emoji panel: 1374 code points, without skin tones, flags, keycaps and ZWJ sequences. Each
is drawn with its emoji presentation. The table is generated by [tools/emoji](../tools/emoji/README.md).

## Tables

A table takes its natural width when that fits. If it does not, long columns wrap, down to about
`minTableColumnChars` characters (14). If even that does not fit, long columns stay at
`readableTableColumnChars` characters (40) and the table scrolls sideways. A character is measured in the table's
text style, so the font scale counts.

Copy on the strip puts the table on the clipboard as tab-separated text, markdown and HTML. `onCopyTable` replaces
that. The same three forms are `Table.toTabSeparated()`, `toMarkdown()` and `toHtml()`.

## Larger views

Expand is shown only when `onExpand` is given. It only reports the block: the app shows the view, so that it does not
go away with a list row that scrolls off.

```kotlin
var expanded by remember { mutableStateOf<UiseMarkdownBlock?>(null) }
UiseMarkdownText(text, onLinkClick = ::open, onExpand = { expanded = it })
expanded?.let { UiseBlockViewerDialog(it, onDismissRequest = { expanded = null }, onLinkClick = ::open) }
```

`UiseBlockViewerDialog` is a full-screen dialog for a code block or a table, with Copy, Close and, for code, Wrap.
Inside it are `UiseCodeView` and `UiseTableView`, which an app can also put on a screen of its own.

## Showing a document

For a whole file, not a message:

- `UiseCodeView(code, language = "kotlin", wrap = false)` shows code or plain text of any size; rows are lazy, a tab
  is four columns, and a line over 1,000 characters goes on in the next row.
- `uiseFindInCode(code, query)` finds up to 5,000 places, ignoring case. Give the result to `UiseCodeView` as
  `matches`, with `currentMatch`; the view tints them and scrolls to the current one. Call it off the main thread.
- `UiseMarkdownColumn(document, onLinkClick)` shows rendered markdown as a lazy list, one item for a block.
- Parse a file with `UiseMarkdownOptions(hardLineBreaks = false)`, so that a line break in the source is a space, and
  raise `maxSourceChars`, `maxBlocks` and `maxLinks`.

## Highlighting

Code is coloured when its language is named: the word after the opening fence, or a file extension given as
`language`. A word that is not known gets the colours of a generic language; no word gives no colours. In a message,
code over 16,000 characters stays plain. The colours are `UiseMarkdownStyle.syntaxColors`; the words come from
[tools/syntax](../tools/syntax/README.md).

## Limits

A message is somebody else's input. The parser stays fast and never throws, whatever it is given:

| What | Limit |
|---|---|
| Source | 65,536 characters; in markdown the rest is not shown, a longer plain text is shown whole but without links |
| Links | 128 in a message; the rest stays text |
| Nesting the parser opens | 32 levels |
| Nesting that is drawn | 8 levels of quotes and lists; deeper ones are drawn on the eighth |
| Blocks | 500 (`maxBlocks`); a message with more is shown as unformatted text |
| Table | 1000 cells; a larger table is shown as unformatted text |

Anything the parser fails on (it should not) is shown as unformatted text as well. The tests time 27 hostile inputs:
deep quotes and lists, runs of `[`, `![`, `*`, `_`, backticks and `<!--`, many short lines, one very long line and
huge tables. The slowest takes about 50 ms on a laptop.

## Differences from the desktop

- Raw HTML is shown as text. The desktop interprets some tags and can swallow text such as `List<String>`.
- Leading spaces of a continuation line are dropped (CommonMark). The desktop keeps them.
- The strip over a code block or a table is always there: a touch screen has no hover.
- A table's narrowest column is about 14 characters, not 20: with 20 a table of three columns already scrolls in a
  bubble of a phone.
- A bubble does not grow wider for code.
- Comments take the colour of the text, dimmed. In Lua, `--[[` opens a block comment.
- The code block's slab is translucent, so that it reads on both bubbles; the desktop's is opaque.
- Emoji inside inline code stay small.

## The parser

[commonmark-java](https://github.com/commonmark/commonmark-java) 0.33 (BSD 2-clause) with its tables and strikethrough
extensions parses the markdown. [autolink-java](https://github.com/robinst/autolink-java) 0.12 (MIT)
finds links in text. Both are pure Java and run in JVM tests.

- The desktop's parser (md4c) also follows CommonMark and GFM, so both clients read a message the same way.
- Quadratic cases and stack overflows found in it were fixed in 0.30 and 0.31. Its nesting and table cells can be
  capped, and are capped lower here.
- `_` and `*` stay apart in its tree, which gives the desktop's underline.
- Task boxes are found by this module, as the task list extension finds them (its marker node is used), but only
  where `[ ]` or `[x]` is written as it is. The extension reads the text after escapes, so `- \[x\] text` would get
  a box too, where md4c shows the text.
- An own parser would be less code but needs the years of hostile-input fixes the library has.

The component turns the tree into a small model, `UiseMarkdownDocument`. It is plain data that can be compared and
tested without Compose.
