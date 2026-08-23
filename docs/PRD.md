# ORO — Product Requirements Document

**Status:** Draft v1 · 2026-08-23
**Platform:** Android first (native, Kotlin). iOS possibly later.
**Positioning:** Privacy-first, on-device voice transcription. The anti-Wispr-Flow.

## 1. Vision

Open the app. Speak. Get high-quality text. The text lands in the clipboard
automatically, ready to paste anywhere — an AI chat, an email, WhatsApp.
Nothing ever leaves the device. No account, no cloud, no API, no tracking.

Using ORO is a deliberate act: the user opens it when they want it. It is
never resident in the background, never hooked into other apps, never
listening.

## 2. Pain points with existing tools (Wispr Flow et al.)

- Demands broad permissions (keyboard/IME integration, accessibility,
  "the app is everywhere").
- Always-present system integration instead of user-invoked usage.
- Cloud transcription — audio leaves the device.
- Complicated flow for a simple job: speech → text → clipboard.

## 3. Core requirements

### Functional
- **F1** Record speech via the device microphone, user-initiated (single tap).
- **F2** Transcribe fully on-device with the best locally-runnable quality.
  Primary languages: German (incl. Swiss Standard German usage) and English;
  the model must be multilingual.
- **F3** Copy the final transcript to the clipboard automatically on
  completion; also provide explicit Copy and Share (system share sheet).
- **F4** Show the transcript in-app, editable before copy/share.
- **F5** Handle long dictation (minutes, not seconds); recording continues
  with screen off.
- **F6** Transcript history stays local (on-device storage only) and can be
  disabled or wiped by the user.

### Non-functional
- **N1 Permissions:** `RECORD_AUDIO` only as a hard requirement. Ideally
  **no `INTERNET` permission at all** (provably offline). If model download
  in-app turns out to be necessary, INTERNET is used exclusively for
  fetching model files and this is documented; preferred alternative:
  bundle a default model in the APK and let users import bigger models via
  the system file picker (no permission needed).
- **N2 Open source:** permissive/compatible licensing throughout so anyone
  can build, install, distribute. F-Droid-friendly: no proprietary
  dependencies, reproducible build as a goal.
- **N3 Offline-only:** no network calls at runtime. No analytics, no
  crash-reporting SaaS, no telemetry of any kind.
- **N4 Quality bar:** German transcription must be good enough to paste
  into an email without heavy correction (target: Whisper small-class
  quality or better as default; optional larger model for max quality).
- **N5 Performance:** transcription of a 1-minute dictation should finish
  in well under a minute on a 2022+ mid-range phone.
- **N6 Simplicity:** one screen does the job. No onboarding maze.

### Explicit non-goals (v1)
- No keyboard/IME integration (that is exactly the Wispr Flow pattern the
  user rejects). Could be a separate opt-in module much later.
- No cloud sync, no accounts.
- No real-time streaming captions; record → transcribe (segmented feedback
  is fine) is acceptable and more accurate.
- No iOS in v1.

## 4. Primary user flow

1. Tap ORO icon (or home-screen shortcut / Quick Settings tile).
2. App opens directly in ready-to-record state; tap mic (or auto-start
   setting) and speak.
3. Stop (tap, or silence auto-stop via VAD).
4. Transcription runs on-device with visible progress; result appears.
5. Transcript is already in the clipboard; user pastes it wherever they
   want, or uses Share / edits first.

## 5. Success criteria

- From app launch to "text in clipboard" in under 15 seconds for a short
  sentence on a mid-range device.
- Installable by anyone: APK on GitHub Releases + F-Droid submission.
- Permission list on the store page: microphone. Nothing else that is
  user-visible or scary.
