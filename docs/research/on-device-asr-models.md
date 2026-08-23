# Research: On-Device ASR Models for German-First Android Transcription

**Date:** 2026-08-23 · **Method:** Hugging Face Hub + primary sources (papers, model cards, engine docs), background research agent. All claims cited; unverified items marked UNVERIFIED.

## TL;DR Recommendation

| Tier | Model | Size | German quality | License | Engine |
|---|---|---|---|---|---|
| **Default (bundle)** | NVIDIA Canary-180m-flash int8 | ~198 MB | WER ~5–6% (large-class), native punctuation+casing | CC-BY-4.0 | sherpa-onnx |
| **Max quality (optional)** | NVIDIA Parakeet-TDT-0.6b-v3 int8 | ~670 MB | FLEURS de 5.04, 25 languages, fast transducer | CC-BY-4.0 | sherpa-onnx |
| **Max quality (Whisper route)** | primeline/whisper-large-v3-turbo-german (ggml q5) | ~550 MB | best measured: avg WER 2.63 | Apache-2.0 | whisper.cpp (after conversion) |
| **Old-phone fallback** | Vosk small de 0.15 | 45 MB | WER 13.75 Tuda-de, streaming, no punctuation | Apache-2.0 | Vosk |

Whisper small (252 MB q8) has ~10–13% German WER — *worse* German than Canary-180m at larger size. Whisper tiny/base German is unusable for quality-first dictation (18–35% WER).

## Verified facts

### Whisper family (GGML, ggerganov/whisper.cpp, MIT)
Sizes (HF file tree): tiny q5_1 31MB / base q5_1 57MB / small q8_0 252MB / medium q5_0 514MB / large-v3-turbo q5_0 547MB.
German WER (Whisper paper, arXiv:2212.04356, Tables 10–13, MLS/CV9/VoxPopuli/FLEURS): tiny 24.9–34.5, base 17.7–24.5, small 10.2–14.8, medium 6.5–12.4, large-v2 4.5–11.2.
Modern German evals (primeline card): stock large-v3-turbo avg 3.65%, primeline turbo-german 2.63% (best on-device German found).

### Excluded — no German
- distil-whisper: English-only (confirmed, `language: en`).
- Moonshine: en + ar/zh/ja/ko/uk/vi — no German (arXiv:2509.02523).
- SenseVoice: zh/en/ja/ko/yue only.
- kyutai stt-1b: en/fr only.

### NVIDIA NeMo models (German confirmed, Android-proven via sherpa-onnx)
- **Canary-180m-flash** (CC-BY-4.0, 182M params): en/es/de/fr, German WER 5.94 (MCV-16.1) / 4.81 (MLS), punctuation+capitalization native. sherpa-onnx int8 export: encoder 126.5MB + decoder 71MB ≈ 198MB. Desktop RTF 0.128 (German); phone estimate 0.3–0.6 (UNVERIFIED).
- **Parakeet-TDT-0.6b-v3** (CC-BY-4.0): 25 languages incl. German (FLEURS de 5.04), robust in noise, int8 export ~670MB; official sherpa-onnx Android demo APKs exist.
- Canary-1b-v2: CC-BY-4.0 but 1B params — too big for phones.

### Speed data points (Android)
- Whisper tiny int8 on Pixel 7: RTF ≈ 0.07 (openai/whisper #506).
- distil-small.en via whisper.cpp on Galaxy S24 Ultra: ~2× real-time (whisper.cpp #1934).
- whisper-large-v3-turbo on Snapdragon 8 Elite NPU: 274ms/chunk encoder (Qualcomm AI Hub — but requires QNN toolchain, licensing unclear).
- Realistic CPU estimates for 2022+ phones: small-q8 RTF 0.5–2.0; turbo-q5 RTF ~1 on flagship CPU. UNVERIFIED per-device.

### Licenses (F-Droid bundling)
- **Safe:** Whisper + GGML files (MIT), whisper.cpp (MIT), sherpa-onnx (Apache-2.0), primeline finetunes (Apache-2.0), NVIDIA Parakeet-v3/Canary-180m-flash (CC-BY-4.0, attribution required, commercial OK), Vosk de models (Apache-2.0), Meta Omnilingual ASR (Apache-2.0).
- **NOT bundleable:** Flurin17 Swiss German turbo (CC-BY-NC-4.0 — offer only as user-initiated download with license notice), old canary-1b (NC).

### Swiss German caveat
All recommended models target Standard German (fine for Swiss speakers dictating Hochdeutsch). True dialect (Schwiizerdütsch → text) exists only as CC-BY-NC finetune — cannot be bundled in a freely distributable app.

## Download URLs
- Canary int8: `https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8/resolve/main/{encoder.int8.onnx,decoder.int8.onnx,tokens.txt}` (tarball also in sherpa-onnx GitHub releases)
- Parakeet int8: `https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8/resolve/main/{encoder.int8.onnx,decoder.int8.onnx,joiner.int8.onnx,tokens.txt}`
- Whisper turbo q5: `https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-large-v3-turbo-q5_0.bin`
- Whisper small q8: `https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q8_0.bin`
- Vosk de small: `https://alphacephei.com/vosk/models/vosk-model-small-de-0.15.zip`

## Sources
Whisper paper arXiv:2212.04356 · huggingface.co/ggerganov/whisper.cpp · huggingface.co/primeline/whisper-large-v3-turbo-german · huggingface.co/nvidia/canary-180m-flash · huggingface.co/nvidia/parakeet-tdt-0.6b-v3 · k2-fsa.github.io/sherpa/onnx (pretrained models, NeMo/Canary docs) · github.com/k2-fsa/sherpa-onnx · alphacephei.com/vosk/models · huggingface.co/FunAudioLLM/SenseVoiceSmall · huggingface.co/distil-whisper/distil-large-v3.5 · huggingface.co/moonshine-ai/moonshine + arXiv:2509.02523 · huggingface.co/Flurin17/whisper-large-v3-turbo-swiss-german · huggingface.co/qualcomm/Whisper-Large-V3-Turbo · github.com/ggml-org/whisper.cpp discussions #1934, issues #89 · github.com/openai/whisper discussions #506
