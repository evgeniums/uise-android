# Voice recorder

`:uise-voice` is the face of recording a voice message. It records and plays nothing: the caller keeps the recorder,
gives the components its state and hears what the user did.

```kotlin
var state by rememberSaveable(stateSaver = UiseVoiceRecorderState.Saver) {
    mutableStateOf(UiseVoiceRecorderState())
}
val discard = rememberUiseVoiceDiscardState()

fun onEvent(event: UiseVoiceRecorderEvent) {
    val next = state.reduce(event)
    if (next == state) return          // the event does not apply now
    // start, pause, resume or discard the recorder, send the message …
    state = next
}

Column {
    Box(Modifier.weight(1f)) {
        Messages()
        UiseVoiceRecorderScrim(state, ::onEvent, discard, Modifier.matchParentSize())
    }
    UiseVoiceComposer(state, ::onEvent, hasContent, onSendText, discardState = discard) {
        MessageField(Modifier.weight(1f))
    }
}
```

The catalog's "Voice recorder" screen is a whole example with a fake recorder.

## Pieces

| Piece | What it is |
|---|---|
| `UiseVoiceComposer` | the composite: the caller's field, the recorder in its place, the card above, Back and the question |
| `UiseVoiceRecorderScrim` | laid over what is above the composer while recording |
| `UiseVoiceEndButton` | the button at the end: microphone or Send |
| `UiseVoiceMicButton` | the microphone with its gestures |
| `UiseVoiceRecorderRow` | what stands in the field's place |
| `UiseVoiceReviewCard` | the paused recording: length, listen, waveform with crop handles |
| `UiseVoiceRecorderState`, `UiseVoiceRecorderEvent` | what is shown, and what the user did |
| `UiseVoiceDiscardState` | leaving a recording, with the question before a long one |

The composer adds no insets: keep `imePadding` and the navigation bar padding around it, and give the activity
`android:windowSoftInputMode="adjustResize"`, or the window is moved by the keyboard a second time.

## States

| Phase | The row | Above |
|---|---|---|
| `Idle` | the caller's field, then microphone or Send | |
| `Held` | dot, time, "Slide to cancel", microphone | the lock |
| `Pinned` | delete, dot, time, pause, Send | |
| `Paused` | delete, comment, resume, Send | the card |
| `Listening` | the same, resume off | the card, "position / length" |

The caller sets `elapsedMs` while recording, `waveform` when it has one (at the latest on a pause) and `playbackMs`
while playing. It may move to any phase by itself: back to `Idle` when the microphone cannot be opened, to `Paused` at
a length limit. `tooShort` shows the hint "Hold to record, release to send".

`UiseVoiceRecorderState.Saver` keeps what was shown, not your recorder. Keep the recorder where a rotation does not
destroy it, and after a process death drop a restored recording that no longer has anything behind it.

Times read `m:ss.t`. In `Paused` and `Listening` they count the part between the crop handles, which is what Send sends.

## Gestures

- Press the microphone: recording starts and the keyboard closes.
- Release: send.
- Slide toward the start edge (120 dp, at most 40 % of the window's width): cancel. It happens as the finger crosses.
- Slide up (80 dp): lock. Also as the finger crosses.
- The first move picks the axis, so a slide to cancel that drifts upward does not lock.
- A finger the system takes away (a system gesture, the notification shade, a rotation) locks.
- Back, or a tap on the scrim, leaves the recording. From 5 s on it asks first
  (`rememberUiseVoiceDiscardState(confirmAfterMs)`; 0 never asks). The delete button never asks.
- While recording, the scrim takes every touch: what is under it cannot be scrolled.

## Accessibility

- A screen reader and a keyboard cannot hold and slide: their click on the microphone starts a locked recording.
- The microphone and Send are one control to a screen reader, and so are Pause and Resume: it keeps its place as they
  change.
- Recording, pausing, playing and stopping are announced. The time is read as a length when focused, not as it counts.
- The waveform and each crop handle can be adjusted without dragging.
- With animations off the dot does not blink and nothing slides.

## Differences from uise-desktop

The behaviour follows its `VoiceRecorderDialog` and `WaveformBar`, except:

- the recorder is in the composer row, not in a popup;
- sliding to lock or cancel acts as the finger crosses, not at the release;
- a lost touch locks;
- a long recording is discarded by Back or a tap outside only after a question;
- a press too short to record shows a hint;
- the comment field does not take the focus by itself, and Enter starts a new line;
- no waveform is shown while recording.
