# Rich-text editor (`:uise-editor`)

A text field that writes markdown, with a formatting toolbar, for the composer of a chat. It formats as you type, from
the toolbar or from the selection menu, keeps mentions whole, takes formatted and plain paste, and has its own undo. The
markdown it writes is what `:uise-markdown` reads, so a message looks in the chat as it looked in the field.

The module depends on `:uise-markdown` and is apart from `:uise` for the same reason. A project that includes this one
as a composite build substitutes it as it does `:uise`:

```kotlin
substitute(module("com.decfile.uise:uise-editor")).using(project(":uise-editor"))
```

## Using it

```kotlin
val editor = rememberUiseRichTextEditorState(draft.text, draft.mode, UiseRichTextEditorOptions(mentionScheme = "app-mention", maxLength = 4096))
var link by remember { mutableStateOf<UiseLinkRequest?>(null) }

UiseRichTextToolbar(editor, onLinkRequest = { link = it }, onClose = { toolbar = false }, onMentionRequest = { editor.insertText("@") })
UiseRichTextField(
    editor,
    Modifier.fillMaxWidth().heightIn(min = 48.dp, max = 220.dp),
    placeholder = "Message",
    onLinkRequest = { link = it },
    onInsertRejected = { toast("Too long to paste") },
    onAttachmentsPasted = { uris -> attach(uris) },
)
link?.let { request ->
    UiseLinkDialog(request, onConfirm = { url, title -> editor.insertLink(request, url, title); link = null }, onDismiss = { link = null })
}
```

To send, take `editor.markdown()` when `editor.hasFormatting`, else `editor.plainText()`, and mark the message as
markdown or plain to match. `hasFormatting` is true when formatting was applied, or when markdown would show the text
differently from what it says (a line that starts with `- `, for example). Then call `clear()`, which also drops the
undo history. To edit a sent message, `load(markdown, mode)`.

The state is saved across configuration changes: the text, its formatting, the mode and the selection. The undo
history is not.

`UiseRichTextField` takes `keyboardOptions` (default: the platform's), so an app asks for sentence capitals and auto-correct:
`KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = true, keyboardType = KeyboardType.Text)`.

## Modes

`UiseEditingMode` is the desktop's three modes; the toolbar's first menu switches them, and an app stores the mode with
the draft.

| Mode | The field shows | `markdown()` gives |
|---|---|---|
| `Formatted` | the formatting; markers of lists in place of `- ` and `1.` | markdown written from the formatting |
| `Markdown` | the markdown source, with blocks of code in the code font | the source as it is |
| `Plain` | the text | the text, escaped so that markdown shows it as it is |

Leaving Formatted writes the markdown into the field; entering it reads the field's text as markdown. Outside Formatted
the formatting buttons are greyed. Link stays in Markdown mode, where it writes `[text](address)` into the source.

## What it writes

| Formatting | Markdown |
|---|---|
| bold, italic, underline, strikethrough | `**…**`, `*…*`, `_…_`, `~~…~~`, always properly nested |
| inline code | a run of backticks one longer than the longest inside, padded where markdown would strip a space |
| a link | `<address>` when its text is the address, else `[text](address)` |
| a mention | `[text](scheme:target)`, the scheme from `UiseRichTextEditorOptions.mentionScheme` |
| headings 1 to 3 | `# `, `## `, `### ` |
| lists | `- ` and `1. `, nested by 2 and 4 spaces; `[ ]` and `[x]` of a loaded task list are kept |
| a quote | `> ` once per level |
| a block of code | its fence lines, which are text in the field, as on the desktop |
| a divider | `---` |
| a line break | a new line: every new line is a line break in a chat |
| an empty line | a zero-width space, so that the blank line survives |

Escaping is that of CommonMark: a character that could start syntax is escaped where it could, and nothing in code is.
A style that markdown cannot express at its place is left out there, an underline inside a word for example; the rest of
the line keeps its styles. Spaces at the ends of a styled run are moved out of it.

A table of a loaded message is kept as its markdown source, in the code font. It cannot be inserted.

## Mentions and queries

`editor.query` is the word being typed after `@` or `#` at the start of a word, up to 64 characters, or null. An app
shows its list of people while it is not null, filtered by `query.prefix`, and answers with
`insertMention(text, target)`, which replaces the query. `dismissQuery()` hides it until the caret leaves that `@`.
There is no query in code, in a link or in a mention.

A mention is one piece: a selection that cuts it takes it whole, Backspace and Delete remove it at once, typing inside
it goes after it, and a new line inside it starts after it. Mentions cannot go into code, a link or another mention, or
into Plain mode.

## Paste

- Formatted text (HTML on the clipboard) keeps bold, italic, underline, strikethrough, code, links, lists, quotes and
  headings. Colours, fonts and sizes are dropped. In Plain mode the clip's plain text is taken.
- Plain text goes in as it is, markdown included; it takes the styles at the caret, as typing does.
- Content URIs (images, files) go to `onAttachmentsPasted`, not into the text.
- A paste that would pass `maxLength` is refused whole and `onInsertRejected` is called. Typing is not limited.

Copying out of the field gives plain text.

## Undo

`undo()` and `redo()`, the toolbar's buttons, and Ctrl+Z, Ctrl+Shift+Z and Ctrl+Y of a hardware keyboard. Typing is one
step until a pause of a second, a jump of the caret or the first letter after a space. A paste, an insertion, a format
toggle, a block, a divider, an indent step and removing a mention are a step each. The history keeps 100 steps.

## The toolbar

One row 48 dp high: Close (when `onClose` is given), the mode, undo and redo, the inline styles, heading, lists, indent,
quote, code block, divider, link, remove link (while the caret is in a link), mention (when `onMentionRequest` is
given) and clear formatting. Buttons that do not fit go into a ⋯ menu, a grid of icons, in the desktop's order; Close
and the mode never do. The name of a button shows on a long press, and every button has a spoken name. The buttons do
not take the focus, so the keyboard stays open, and the toggles show whether the selection has their style.

The selection menu of the field has Bold, Italic, Underline, Strikethrough, Code, Link and Clear formatting in
Formatted mode, and Link in Markdown mode.

## Emoji

Emoji are text here: `insertText(emoji)` puts one at the caret, as one undo step. The catalog shows `UiseEmojiPanel`
(`:uise-emoji`) in place of the keyboard, at the keyboard's height, and the keyboard coming back closes the panel; a
composer does the same.

## Why a Compose text field

The field is `BasicTextField(TextFieldState)` with the editor's own model of styles. An `InputTransformation` takes
every edit of the keyboard to the model, where the rules of lists, quotes and mentions apply, and an
`OutputTransformation` draws the model: styles, headings and list markers the caret cannot enter. Quote bars, slabs of
code and dividers are drawn behind the text. An `EditText` with spans would have drawn spell-check marks, but would not
fit Compose's theme, selection menu and tests as well.

## Limits

| What | Limit |
|---|---|
| Quote levels | 6 |
| List levels | 7 |
| A query | 64 characters |
| Undo | 100 steps |
| Length | `maxLength` for a paste or an insertion; typing is not limited |

The tests write and read back 2,000 random documents of each kind; a text of 65,536 characters is written and loaded in
well under a second on a laptop.

## Differences from the desktop

- Tables are kept as their source and cannot be inserted.
- No Tab and Shift+Tab: indent and outdent are toolbar buttons.
- No spell-check marks of its own: the keyboard checks spelling.
- Escaping is correct for CommonMark, where the desktop escapes a subset.
- Emoji are characters drawn by the system font, not images, and there are no `:shortcodes:`.
- A blank line inside a block of code is kept.
- Enter is a new line: sending is the composer's.
- Enter on an empty list item or quote line leaves it, and Backspace at the start of a list, quote or heading line
  removes its format first, as phone editors do.
