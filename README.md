# ORO

**Private, on-device voice transcription for Android. Open the app, speak, paste anywhere.**

ORO turns speech into text entirely on your phone and puts the result straight into
your clipboard — ready to paste into an AI chat, an email, WhatsApp, anywhere.
It is the deliberate opposite of always-on dictation services:

- **One permission: the microphone.** ORO does not request the INTERNET
  permission — it is *provably* incapable of sending your voice or your words
  anywhere. No cloud, no API, no account, no telemetry.
- **You decide when it runs.** No keyboard integration, no accessibility hooks,
  no background services. Using ORO is an explicit act: open it, speak, take
  your text.
- **Serious quality, locally.** ORO bundles NVIDIA's Canary-180m-flash speech
  model (int8) running on [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) —
  near large-model German accuracy with automatic punctuation and
  capitalization, in under 200 MB. Supported languages: **German, English,
  French, Spanish**.
- **Open source.** MIT-licensed. Anyone can read, build, and install it.

*Deutsch: ORO transkribiert Sprache komplett lokal auf dem Gerät — keine
Cloud, keine API, nur die Mikrofon-Berechtigung. Öffnen, sprechen, Text aus
der Zwischenablage überall einfügen.*

## How it works

Tap the microphone and dictate. A voice-activity detector (Silero VAD) splits
your speech into utterances that are transcribed while you keep talking. When
you stop, the final text is already in your clipboard. Long dictations are
fine; the screen stays on while recording.

```
Microphone ─► Silero VAD ─► Canary-180m (sherpa-onnx, on-device) ─► Text ─► Clipboard
```

## Building

Prerequisites: JDK 17, Android SDK (platform 35). No NDK required.

```bash
# 1. Fetch the large binaries excluded from git (engine AAR + models, ~250 MB)
./scripts/fetch-deps.sh        # Windows: powershell -File scripts\fetch-deps.ps1

# 2. Build
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. It is large (~250 MB) because
the speech model ships inside — that is the price of "no network, ever", and we
pay it gladly.

## Roadmap

- Import bigger models (Parakeet-TDT 0.6b, Whisper turbo German) via the system
  file picker — no new permissions.
- Optional local history.
- Screen-off dictation (foreground service, opt-in).
- iOS (much later).

See `docs/PRD.md` and `docs/ARCHITECTURE.md` for the full product and
technical rationale, and `docs/research/` for the model/engine evaluation.

## Verifying releases

Official APKs are signed with this certificate (SHA-256):

```
57:4A:C7:40:27:9A:81:3F:97:85:2F:49:A6:96:E4:46:55:14:41:73:26:3F:65:AB:6F:5F:D6:D8:63:B2:AB:B1
```

Check a downloaded APK with:
`apksigner verify --print-certs ORO-vX.Y.Z.apk`
If the digest differs, the APK is not from us — do not install it.

## Licenses & attribution

- ORO code: [MIT](LICENSE).
- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx): Apache-2.0.
- Speech model: [NVIDIA Canary-180m-flash](https://huggingface.co/nvidia/canary-180m-flash),
  © NVIDIA, licensed **CC-BY-4.0** (int8 ONNX export by
  [csukuangfj](https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8)).
- [Silero VAD](https://github.com/snakers4/silero-vad): MIT.
