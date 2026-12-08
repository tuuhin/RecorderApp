# onnx-tooling

Host-side Python tooling for preparing the DeepFilterNet 3 ONNX graphs used by the
speech-enhancement engine. **Not** part of the Android build — it runs on a developer
machine (or CI), never on the device.

## Why conversion is needed

The graphs published upstream (`models/DeepFilterNet3_onnx.tar.gz` in
[`Rikorose/DeepFilterNet`](https://github.com/Rikorose/DeepFilterNet)) are **batch** exports.
They cannot be driven frame by frame:

- their `GRU` nodes start from a baked-in zero hidden state on every `Run()`, so the
  recurrent state cannot be carried across hops; and
- their causal convolution front-ends zero-pad the time axis themselves, which replaces
  the real history of every frame with zeros when a single frame is fed.

`prepare_models.py` performs two deterministic edits and verifies the result is bit-exact
against the original batch graph:

1. every `GRU` node gets a new `state_in_<i>` input (replacing `initial_h`) and exposes its
   `Y_h` as `state_out_<i>`;
2. the time-axis `Pad` of the encoder input convolutions is disabled and a `Slice` keeps
   only the last time step, so the caller (the C++ engine) supplies real history frames (3-frame window for `enc`,
   5-frame for `df_dec`).

The C++ engine (`src/main/cpp/enhancer_core/src/onnx_backend.cpp`) rejects a graph without
`state_in_*` inputs, so the raw downloads must be converted before use.

## Files

| File                             | Role                                                                                                                                                                                                                |
|----------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `prepare_models.py`              | batch → streaming graph conversion (+ equivalence check), needed by the tests / app                                                                                                                                 |
| `optimize_models.py`             | fuses/prunes the streaming graphs, verifies them and reports node/size deltas; rewrites the `Einsum` grouped linears (`--grouped-linear matmul` or `conv`), `--quantize` and `--frames T` (encoder only) are opt-in |
| `fast_opt/`                      | vendored Apache-2.0 fusion passes from [`fast-dpdfnet`](https://github.com/suyash-singh101/fast-dpdfnet) (`graph_opt.py`, `LICENSE`, `ATTRIBUTION.md`)                                                              |
| `dynamic_t_export.md`            | spec for multi-frame (`T > 1`) exports: which `Slice`s force one frame, which conv history becomes an input, engine-side work                                                                                       |
| `reference_streaming.py`         | Python re-implementation of the streaming pipeline; the executable spec for the C++ engine and the source of the C++ reference vectors (needs upstream `libdf`, so it is not covered by `requirements.txt`)         |
| `generate_reference.py`          | regenerates the C++ DSP unit-test reference vectors from the official `libdf` (needs `deepfilternet==0.5.6`)                                                                                                        |
| `generate_enhancer_reference.py` | regenerates the end-to-end enhancer/ONNX reference vectors via `reference_streaming.py` (needs `libdf` + the prepared streaming graphs)                                                                             |
| `requirements.txt`               | pinned deps for `prepare_models.py` / `optimize_models.py` (`numpy`, `onnx`, `onnxruntime`)                                                                                                                         |

## Running it

The normal path is the module-level asset script, which downloads the raw graphs, builds a
throwaway `uv` environment, converts, and drops the prepared graphs into the Android test
assets:

```bash
./build_tests_assets.sh          # add --force to re-download / re-convert
```

Manually:

```bash
uv venv .venv --python 3.14 --allow-existing
uv pip install --python .venv/bin/python -r requirements.txt
.venv/bin/python prepare_models.py --model-dir <raw graphs> --out-dir <out>
```

`prepare_models.py` emits `enc_stream.onnx`, `erb_dec_stream.onnx`, `df_dec_stream.onnx`;
the engine expects them renamed to `enc.onnx`, `erb_dec.onnx`, `df_dec.onnx` next to
`config.ini`.

## Optimising the streaming graphs

`optimize_models.py` runs after `prepare_models.py` and works on the *streaming* graphs (never on the batch exports): it
keeps every `state_in_*` / `state_out_*` tensor, the
last-frame `Slice`s and the zeroed front-end `Pad`s exactly as they are, and only removes
work that does not contribute to an output.

```bash
.venv/bin/python optimize_models.py --model-dir <streaming graphs> --out-dir <out>
.venv/bin/python optimize_models.py --out-dir <out> --quantize   # QInt8 MatMul weights
.venv/bin/python optimize_models.py --out-dir <out> --frames 16  # encoder only, T>1
```

What it does per graph:

1. the vendored `fast_opt` passes (`_fuse_split_convs`, `_fuse_grouped_linears`) — on the
   DeepFilterNet exports none of them match, which the report states per pass;
2. `_fold_static_pad_pads` — `df_dec` computes its `df_convp` pad amount with a
   constant-only subgraph; it is folded into an initializer;
3. `_rewrite_grouped_linears` — every `GroupedLinear` (`Einsum "btgi,gih->btgh"`) becomes an
   explicit batched `MatMul` (`--grouped-linear matmul`, default) or a grouped 1x1 `Conv`
   (`--grouped-linear conv`). Both are exact (`max|diff| = 0.0`); the equation is parsed and
   only the provable batched-grouped-linear form is touched;
4. the dead-code prune — the graphs still carry the `*_pre` "buffer" chains whose output
   nobody reads and the zero-initial-state chains orphaned by `_expose_gru_states()`;
5. a topological sort — `prepare_models.py` appends its `Slice` nodes *after* their
   consumers, so the shipped files fail `onnx.checker` ("nodes must be topologically
   sorted"). ONNX Runtime tolerates that; the optimised files are valid.

Measured on the current models (single-threaded ONNX Runtime, desktop x86):

| graph     | nodes (input → out) | bytes (input → out)               | `MatMul` ms/call | `Conv` ms/call   |
|-----------|---------------------|-----------------------------------|------------------|------------------|
| `enc`     | 157 → 140 / 134     | 1 954 583 → 1 954 350 / 1 953 934 | 0.0735 (−4.9 %)  | 0.0699 (−9.6 %)  |
| `erb_dec` | 112 → 110 / 106     | 3 293 339 → 3 294 518 / 3 294 220 | 0.0588 (−4.4 %)  | 0.0519 (−15.6 %) |
| `df_dec`  | 115 → 105 / 99      | 3 341 525 → 3 341 798 / 3 341 419 | 0.0874 (−5.4 %)  | 0.0781 (−15.5 %) |

(baseline `Einsum`: 0.0773 / 0.0615 / 0.0924 ms). Both forms are bit-identical to the input
on every output; the conv form also has fewer nodes, so it is the cheaper of the two. It is
not the default because the `MatMul` form is what the documented INT8 policy targets (and
what the vendored `_fuse_grouped_linears` produces); pass `--grouped-linear conv` when CPU
matters more than an INT8 experiment.

`--verify` (default on) runs the input and the optimised graph in ONNX Runtime on
deterministic inputs derived from the graph's own metadata and cross-checked against
`config.ini`, seeds the recurrent states with small non-zero values, and asserts
`max |diff| < 1e-4` on every output. Measured on the current models: **bit-identical**
(`0.0`) for all three graphs, for both grouped-linear forms.

`--quantize` restricts per-channel `QInt8` to the nodes the rewrite produced (`nodes_to_quantize`), so the GRUs, the
`lsnr`/`df_fc_a` heads and all other float tensors
stay FP32. Results on ONNX Runtime 1.32:

* `--grouped-linear matmul` (3-D weight): ONNX Runtime turns the node into
  `DynamicQuantizeMatMul`, which only accepts 2-D weights, so the graph fails at run time ("b zero point is not valid").
  The script reports that, **deletes** the file, and prints
  the per-tensor diagnostic instead (enc −9.6 %, `lsnr` off by 2.0).
* `--grouped-linear conv`: quantises through `ConvInteger`/`QLinearConv` and runs (enc −9.6 %, erb_dec −1.3 %, df_dec
  −3.3 %), but it is **slower** on x86 (enc +6 %,
  erb_dec +15 %, df_dec +10 %), drifts (`lsnr` ±1.7, `emb` 4.7e-2), and the GRU matrices —
  80–95 % of each file — cannot be quantised dynamically at all. Not shipped.

`--frames T` emits a multi-frame encoder (`enc_t<T>.onnx`, not shipped) and verifies it
against the `T = 1` graph replayed frame by frame; the grouped-linear rewrite runs before
that, so both features compose. Multi-frame `erb_dec` / `df_dec` are specified in
`dynamic_t_export.md` and deferred.

The fusion passes are a vendored port of
[`fast-dpdfnet`](https://github.com/suyash-singh101/fast-dpdfnet) (Apache-2.0, code only —
no Ceva DPDFNet weights are involved); provenance and the exact modifications are in
`fast_opt/ATTRIBUTION.md`.

## Reference-vector generators

`generate_reference.py` and `generate_enhancer_reference.py` regenerate the raw float32
vectors the C++ unit tests compare against. They are not needed to build the Android test
assets, need the extra `deepfilternet==0.5.6` (`libdf`) dependency, and are run by hand
against the prepared streaming graphs:

```bash
python generate_reference.py                                   # → ../../src/main/cpp/dsp/test/data
python generate_enhancer_reference.py --model-dir <streaming graphs> --out <dir>
```

## Producer-side only

This Python project exists **only to create the model files** — it never ships to the device
and the app never runs it. The converted graphs are uploaded once to Hugging Face at
[`tuuhin/deepfilternet3-onnx`](https://huggingface.co/tuuhin/deepfilternet3-onnx), and the app
downloads the *already-converted* files from there at runtime — the same pattern
`data:transcribe-model-manager` uses for its speech models (`model_uri` + `checksum_sha256`).

The app reads the download URLs, sizes and SHA-256 checksums from
`src/main/assets/models.json`. To publish a new version:

1. run `prepare_models.py` on the raw upstream graphs;
2. rename the outputs to `enc.onnx`, `erb_dec.onnx`, `df_dec.onnx` (keep `config.ini` as is);
3. upload all four to the Hub repo;
4. update `models.json` with the new sizes and checksums (`shasum -a 256 <file>`).
