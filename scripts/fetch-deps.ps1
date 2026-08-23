# Fetches the binaries that are too large for git and verifies their SHA-256:
#   - sherpa-onnx Android AAR (Apache-2.0)
#   - NVIDIA Canary-180m-flash int8 ONNX model (CC-BY-4.0)
#   - Silero VAD ONNX model (MIT)
# Run from the repository root:  powershell -ExecutionPolicy Bypass -File scripts\fetch-deps.ps1
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$libs = Join-Path $root 'app\libs'
$models = Join-Path $root 'app\src\main\assets\models'
New-Item -ItemType Directory -Force $libs | Out-Null
New-Item -ItemType Directory -Force (Join-Path $models 'canary') | Out-Null

$files = @(
    @{ Url = 'https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.6/sherpa-onnx-1.13.6.aar'
       Path = Join-Path $libs 'sherpa-onnx-1.13.6.aar'
       Sha256 = '0012d9a28f15bd6fb966b62b70a75da3990512fdccce28b83098248ce4be1698' }
    @{ Url = 'https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8/resolve/main/encoder.int8.onnx'
       Path = Join-Path $models 'canary\encoder.int8.onnx'
       Sha256 = '7a75b4e2a5857a6dcc0819503bbe3fad66943db4a3ccf21d3f27c633667d303f' }
    @{ Url = 'https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8/resolve/main/decoder.int8.onnx'
       Path = Join-Path $models 'canary\decoder.int8.onnx'
       Sha256 = 'e41a2ab9c0c2fe81a1e8ade5a45fb02a74bc4db7d1f91b89a54a25e2cf79cba2' }
    @{ Url = 'https://huggingface.co/csukuangfj/sherpa-onnx-nemo-canary-180m-flash-en-es-de-fr-int8/resolve/main/tokens.txt'
       Path = Join-Path $models 'canary\tokens.txt'
       Sha256 = '2dae6fc7815f9640645e0c765522b278ee0cef49b482d91f6913e334628d3e77' }
    @{ Url = 'https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx'
       Path = Join-Path $models 'silero_vad.onnx'
       Sha256 = '9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6' }
)

foreach ($file in $files) {
    if (-not (Test-Path $file.Path)) {
        Write-Output "fetch:  $($file.Url)"
        curl.exe -sS -f -L -o $file.Path $file.Url
    }
    $actual = (Get-FileHash -Algorithm SHA256 -Path $file.Path).Hash.ToLowerInvariant()
    if ($actual -ne $file.Sha256) {
        Remove-Item -Force $file.Path
        throw "CHECKSUM MISMATCH: $($file.Path) (got $actual)"
    }
    Write-Output "ok:     $($file.Path)"
}
Write-Output 'Done.'
