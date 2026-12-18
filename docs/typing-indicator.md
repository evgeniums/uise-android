# Typing indicator

`UiseTypingIndicator` is a line of text with three running dots before it ("typing", "Anna is typing"). It follows the
desktop's `uise::TypingIndicator` (`uise-desktop/src/typingindicator.cpp`, `resources/style/typingindicator.qss`).

- Three dots on a common line. A bump runs over them from the first to just past the last one and then pauses, one
  cycle a second, linear (`typingDotBump`). The dot under the bump grows to 1.7 times its radius (the desktop's 1.5, a little more for a phone) and grows upward.
- Dots and text are one colour. Sizes are in em of the text, so they follow the font scale; the desktop's 1.5 px
  radius and 2 px gap at 13 px became 0.14 em and 0.16 em.
- The dots are inline content of the text: wrapping, the ellipsis and `minLines`/`maxLines` work as for any text.
- With system animations off (`UiseTheme.motion.enabled` false) the dots stand still, none of them lifted.
- A screen reader hears the text only. `UiseTypingDots` draws just the dots; `phase` freezes the bump (gallery, goldens).
- The text carries no trailing "…": the dots say it.
