#!/usr/bin/env bash

# Downloads every model and audio file the instrumented tests need into
# src/androidTest/assets (gitignored). Run this once before
# `./gradlew :data:transcribe-native:connectedDebugAndroidTest`.
#
# Usage:
#   ./test_scripts/build_test_scripts.sh            # skip files already present
#   ./test_scripts/build_test_scripts.sh --force    # re-download everything

set -euo pipefail

cd "$(dirname "$0")"

ASSETS_DIR="./src/androidTest/assets"
TEMP_DIR="$(mktemp -d -t transcribe_native_assets_XXXXXX)"
FORCE=0
[ "${1:-}" = "--force" ] && FORCE=1

cleanup() {
    echo "==> Cleaning up temporary workspace..."
    rm -rf "${TEMP_DIR}"
}
trap cleanup EXIT

download() {
    local url="$1"
    local dest="$2"

    if [ "${FORCE}" -eq 0 ] && [ -s "${dest}" ]; then
        echo "    [SKIP]  $(basename "${dest}") (already present)"
        return
    fi

    mkdir -p "$(dirname "${dest}")"
    echo "    [GET]   $(basename "${dest}")"
    curl -fSL --retry 3 --retry-delay 2 -o "${dest}" "${url}"
}

echo "==> Silero VAD"
download \
    "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx" \
    "${ASSETS_DIR}/vad/silero_vad.onnx"

echo "==> Streaming Zipformer (en, 2023-06-26)"
ZIPFORMER_URL="https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-2023-06-26/resolve/main"
download \
    "${ZIPFORMER_URL}/encoder-epoch-99-avg-1-chunk-16-left-128.int8.onnx" \
    "${ASSETS_DIR}/zip_former/encoder.onnx"
download \
    "${ZIPFORMER_URL}/decoder-epoch-99-avg-1-chunk-16-left-128.int8.onnx" \
    "${ASSETS_DIR}/zip_former/decoder.onnx"
download \
    "${ZIPFORMER_URL}/joiner-epoch-99-avg-1-chunk-16-left-128.int8.onnx" \
    "${ASSETS_DIR}/zip_former/joiner.onnx"
download \
    "${ZIPFORMER_URL}/tokens.txt" \
    "${ASSETS_DIR}/zip_former/tokens.txt"

echo "==> Online punctuation (en, 2024-08-06)"
PUNC_ARCHIVE="sherpa-onnx-online-punct-en-2024-08-06"
if [ "${FORCE}" -eq 1 ] || \
   [ ! -s "${ASSETS_DIR}/punctuation/model.int8.onnx" ] || \
   [ ! -s "${ASSETS_DIR}/punctuation/bpe.vocab" ]; then
    download \
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/punctuation-models/${PUNC_ARCHIVE}.tar.bz2" \
        "${TEMP_DIR}/${PUNC_ARCHIVE}.tar.bz2"
    tar -xjf "${TEMP_DIR}/${PUNC_ARCHIVE}.tar.bz2" -C "${TEMP_DIR}"
    mkdir -p "${ASSETS_DIR}/punctuation"
    cp "${TEMP_DIR}/${PUNC_ARCHIVE}/model.int8.onnx" "${ASSETS_DIR}/punctuation/model.int8.onnx"
    cp "${TEMP_DIR}/${PUNC_ARCHIVE}/bpe.vocab" "${ASSETS_DIR}/punctuation/bpe.vocab"
else
    echo "    [SKIP]  punctuation models (already present)"
fi

echo "==> Test audio"
download \
    "${ZIPFORMER_URL}/test_wavs/0.wav" \
    "${ASSETS_DIR}/test_wavs/0.wav"
download \
    "${ZIPFORMER_URL}/test_wavs/1.wav" \
    "${ASSETS_DIR}/test_wavs/1.wav"

echo "==> Test assets ready in ${ASSETS_DIR}"
