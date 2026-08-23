#!/usr/bin/env bash
# Fetches the binaries that are too large for git and verifies their SHA-256:
#   - sherpa-onnx Android AAR (Apache-2.0)
#   - NVIDIA Canary-180m-flash int8 ONNX model (CC-BY-4.0)
#   - Silero VAD ONNX model (MIT)
# Run from the repository root:  ./scripts/fetch-deps.sh
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
libs="$root/app/libs"
models="$root/app/src/main/assets/models"
mkdir -p "$libs" "$models/canary"

fetch() {
    local url="$1" path="$2" sha256="$3"
    if [ ! -f "$path" ]; then
        echo "fetch:  $url"
        curl -sS -f -L -o "$path" "$url"
    fi
    if ! echo "${sha256}  ${path}" | sha256sum -c - >/dev/null 2>&1; then
        echo "CHECKSUM MISMATCH: $path" >&2
        rm -f "$path"
        exit 1
    fi
    echo "ok:     $path"
}

fetch "https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.6/sherpa-onnx-1.13.6.aar" \
      "$libs/sherpa-onnx-1.13.6.aar" \
      "0012d9a28f15bd6fb966b62b70a75da3990512fdccce28b83098248ce4be1698"
fetch "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8/resolve/main/encoder.int8.onnx" \
      "$models/canary/encoder.int8.onnx" \
      "7a75b4e2a5857a6dcc0819503bbe3fad66943db4a3ccf21d3f27c633667d303f"
fetch "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8/resolve/main/decoder.int8.onnx" \
      "$models/canary/decoder.int8.onnx" \
      "e41a2ab9c0c2fe81a1e8ade5a45fb02a74bc4db7d1f91b89a54a25e2cf79cba2"
fetch "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8/resolve/main/tokens.txt" \
      "$models/canary/tokens.txt" \
      "2dae6fc7815f9640645e0c765522b278ee0cef49b482d91f6913e334628d3e77"
fetch "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx" \
      "$models/silero_vad.onnx" \
      "9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6"

echo "Done."
