# Dynamic-T (`T > 1`) export — status, spec and change plan

Scope: emitting DeepFilterNet 3 graphs that consume and produce **`T` frames per
`Run()`** instead of the single frame the current streaming graphs are locked to. Nothing
here ships yet; the app keeps using the `T = 1` graphs from
`src/androidTest/assets/model/` (and the Hub copy referenced by `src/main/assets/models.json`).

| Graph     | Plan  | Implementation                                                        |
|-----------|-------|-----------------------------------------------------------------------|
| `enc`     | below | **implemented** — `optimize_models.py --frames T`, verified bit-exact |
| `erb_dec` | below | deferred (validated bit-exact in a throw-away harness)                |
| `df_dec`  | below | deferred (validated bit-exact in a throw-away harness)                |

Deferred means: the transformation is specified and was numerically confirmed while
writing this document, but it is not produced by the shipped script yet, because it only
becomes useful together with the C++ multi-frame path (`model_runner::run_*_frames`, see
"Engine side" at the end), and shipping graphs nobody consumes would only double the
model artefacts.

```bash
python optimize_models.py --frames 16 --out-dir out-t16   # writes enc_t16.onnx only
```

---

## 1. Where `T = 1` is baked in

`prepare_models.py::_keep_last_time_step()` appends a `Slice` node that keeps the *last*
index of a time axis and rewires every consumer to it. Those eight nodes are the only
thing that forces one output frame per call.

| Graph     | Slice node (node name)                     | Input → output                          | Axis | Initializers (starts / ends / axes)                                                  |
|-----------|--------------------------------------------|-----------------------------------------|------|--------------------------------------------------------------------------------------|
| `enc`     | `e0_slice`                                 | `e0_pre` → `e0`                         | 2    | `e0_s_starts` `[-1]` / `e0_s_ends` `[INT_MAX]` / `e0_s_axes` `[2]`                   |
| `enc`     | `c0_slice`                                 | `c0_pre` → `c0`                         | 2    | `c0_s_starts` `[-1]` / `c0_s_ends` `[INT_MAX]` / `c0_s_axes` `[2]`                   |
| `erb_dec` | `emb_slice`                                | `emb` → `emb_lastframe`                 | 1    | `emb_s_starts` `[-1]` / `emb_s_ends` / `emb_s_axes` `[1]`                            |
| `erb_dec` | `e0_slice` … `e3_slice`                    | `eN` → `eN_lastframe`                   | 2    | `eN_s_starts` `[-1]` / `eN_s_ends` / `eN_s_axes` `[2]`                               |
| `df_dec`  | `emb_slice`                                | `emb` → `emb_lastframe`                 | 1    | `emb_s_starts` `[-1]` / `emb_s_ends` / `emb_s_axes` `[1]`                            |
| `df_dec`  | `/df_convp/df_convp.2/Conv_output_0_slice` | `…Conv_output_0_pre` → `…Conv_output_0` | 2    | `/df_convp/df_convp.2/Conv_output_0_s_starts` `[-1]` / `…_s_ends` / `…_s_axes` `[2]` |

In `enc`, `e0_pre` is produced by `/erb_conv0/3/Relu` and `c0_pre` by
`/df_conv0/4/Relu`; in `df_dec` the `…_pre` tensor comes from `/df_convp/df_convp.2/Conv`.
In `erb_dec`, `emb` and `e0..e3` are **graph inputs**, so those slices were inserted as
`input → *_lastframe` and every consumer reads `*_lastframe`.

## 2. Operators that actually mix time (and therefore need history)

Everything else in the three graphs is pointwise or frequency-only (`[1, 3]` /
`[1, 2]` kernels, 1x1 convs, `Einsum` `btgi,gih->btgh`, `MatMul`, `GRU`, `Relu`,
`Sigmoid`, `Tanh`, shape plumbing).

| Graph     | Node                        | Kernel / pads / group                                      | Time history needed |
|-----------|-----------------------------|------------------------------------------------------------|---------------------|
| `enc`     | `/erb_conv0/1/Conv`         | `[3,3]`, pads `[0,1,0,1]`, group 1                         | 2 ERB frames        |
| `enc`     | `/df_conv0/1/Conv`          | `[3,3]`, pads `[0,1,0,1]`, group 2                         | 2 spec frames       |
| `df_dec`  | `/df_convp/df_convp.1/Conv` | `[5,1]`, pads 0, group 2                                   | 4 `c0` frames       |
| `erb_dec` | —                           | every conv is `[1,1]`/`[1,3]` with **frequency** pads only | none                |

The time `Pad` nodes of the encoder front-end (`/erb_conv0/0/Pad`, `/df_conv0/0/Pad`)
already have their pads replaced by the zero initializers
`_erb_conv0_0_Pad_zero_pads` / `_df_conv0_0_Pad_zero_pads`, i.e. the caller supplies the
history *inside* the input tensor. `df_dec`'s `/df_convp/df_convp.0/Pad` is different: it
prepends **4 zero frames** on the time axis (pads `[0,0,4,0,0,0,0,0]`) so that conv output
index `o` is frame `o`; those leading zeros only ever reach conv outputs the `T = 1` export
discards, which is why the `T > 1` plan keeps the node.

## 3. Per-graph transformation

### 3.1 `enc` — implemented

1. Delete `e0_slice`; let `/erb_conv0/3/Relu` write `e0` (it currently writes `e0_pre`).
2. Delete `c0_slice`; let `/df_conv0/4/Relu` write `c0`.
3. Prune the now-unused `e0_s_*` / `c0_s_*` initializers, then topologically sort.

Nothing else changes: the front-end pads stay zeroed, the GRU keeps
`state_in_0`/`state_out_0`, and the time axis keeps its symbolic `S`.

Interface (`T` new frames):

| Tensor                    | Shape                                                                   | Note                          |
|---------------------------|-------------------------------------------------------------------------|-------------------------------|
| `feat_erb`                | `[1, 1, T+2, 32]`                                                       | 2 history frames + `T` new    |
| `feat_spec`               | `[1, 2, T+2, 96]`                                                       | 2 history frames + `T` new    |
| `state_in_0`              | `[1, 1, 256]`                                                           | unchanged                     |
| `e0` / `e1` / `e2` / `e3` | `[1, 64, T, 32]` / `[1, 64, T, 16]` / `[1, 64, T, 8]` / `[1, 64, T, 8]` | one frame per output index    |
| `emb`                     | `[1, T, 512]`                                                           |                               |
| `c0`                      | `[1, 64, T, 96]`                                                        |                               |
| `lsnr`                    | `[1, T, 1]`                                                             |                               |
| `state_out_0`             | `[1, 1, 256]`                                                           | `Y_h` is one step for any `T` |

Verified: one `T=16` call against 16 frame-by-frame `T=1` calls → `max |diff| = 0.0` on
every output and on the final state (`T = 2, 8, 16, 32` all exact).

### 3.2 `erb_dec` — deferred

1. Delete `emb_slice` and `e0_slice` … `e3_slice`; every consumer of `*_lastframe` reads
   the graph input directly.
2. Prune `emb_s_*` / `e0_s_*` … `e3_s_*`, topologically sort.

No new inputs or outputs: `emb` `[1,T,512]`, `e0` `[1,64,T,32]`, `e1` `[1,64,T,16]`,
`e2`/`e3` `[1,64,T,8]`; `m` becomes `[1,1,T,32]`, states stay `[1,1,256]`.
There is no decoder-side history because every decoder conv is frequency-only.

Verified in a throw-away harness at `T=12`: `m` and both states match the `T=1` replay
exactly (`0.0`).

### 3.3 `df_dec` — deferred

1. Delete `emb_slice`; consumers read `emb` directly. `emb` carries **only the new
   frames** (`[1,T,512]`) — the graph only ever reads one `emb` frame, and the `T = 1`
   caller already passes a 5-frame window whose first four frames are ignored.
2. Keep `/df_convp/df_convp.0/Pad` and the `…Conv_output_0_slice` node, but change the
   initializer `…Conv_output_0_s_starts` from `[-1]` to `[4]` (`_s_ends` stays
   `INT_MAX`, `_s_axes` stays `[2]`).
   With `c0` shaped `[1,64,T+4,96]` the `Pad` makes it `T+8`, the conv emits `T+4` rows and
   the slice keeps rows `4 … T+3`, i.e. exactly the `T` new frames, each a causal 5-tap
   window over `c0`. Dropping the `Pad` instead would be wrong: the first four conv rows
   would consume “history” that is really the first new frames.
3. Prune `emb_s_*`, topologically sort.

Interface: `emb` `[1,T,512]`, `c0` `[1,64,T+4,96]` (4 history + `T` new), states
`[1,1,256]`; `coefs` becomes `[1,T,96,10]` (`df_order * 2 = 10` in the last axis) and
`235` becomes `[1,T,1]`.

Verified in a throw-away harness at `T=12`: `coefs`, `235` and both states match the
`T = 1` replay exactly (`0.0`).

## 4. Invariants

* `state_in_*` / `state_out_*` names, shapes (`[1,1,256]`) and semantics do not change:
  the native `GRU` consumes the whole sequence and `Y_h` is one step regardless of `T`.
* `config.ini` is unchanged (`nb_erb=32`, `nb_df=96`, `conv_ch=64`, `emb_hidden_dim=256`,
  `df_hidden_dim=256`, `df_order=5`).
* STFT-side delay buffers stay in C++ and are untouched by this export:
  `roll_y` (`df_order + conv_lookahead` = 7 frames), `roll_x`
  (`max(df_order, lookahead)` = 5 frames), `emb_hist`/`c0_hist` (5 frames) in
  `enhancer_session`/`enhancer_state` (`src/main/cpp/enhancer_core`). The model-side
  history windows (`enc` 2 frames, `df_dec` 4 frames) remain a subset of those rings.
* A `T > 1` encoder must not be paired with `T = 1` decoders (or vice versa): the taps and
  the `c0`/`emb` frames would disagree.

## 5. Engine side (deferred, no C++ change made)

`onnx_backend.h` already documents the intended contract in the
`TODO(multi-frame)` block of `onnx_backend_runner`, and `model_runner` has loop-based
defaults for `run_encoder_frames` / `run_erb_decoder_frames` / `run_df_decoder_frames`.
The graphs above match that contract exactly, so the remaining work is:

1. Override the three `*_frames` methods on `onnx_backend_runner` to do one
   `Ort::Session::Run` per chunk, with `stacked_frames.frames == T + window - 1`
   (`window_frames` = 3 for `enc`, 5 for `df_dec`) and the `T`-frame output layouts above.
2. Relax the load-time shape validation in `onnx_backend.cpp` (it currently expects the
   per-frame shapes and would reject a `T`-capable graph that still declares symbolic `S`).
3. Split batches at stage-gating boundaries: `run_erb_decoder` and `run_df_decoder` are
   only called for frames whose LSNR stage needs them, so a batched call may only cover *consecutive* frames that all
   need that decoder — otherwise the recurrent state would
   advance over frames the per-frame path skips.
4. Keep the chunking decision (`frames_per_call`) above the model layer; `T` must be a
   constant per session because the exported graphs keep a symbolic time axis but the
   ring buffers size themselves from `T`.
5. Tests: replay a chunked run against the per-frame path over the Valentini clips (`speech48.wav`) and assert
   sample-aligned equality, plus a `T` sweep (`1, 2, 8, 16`), a gating-boundary case (single frame between two batches)
   and a
   `reset()` mid-chunk.

## 6. Reproducing the numbers in this document

```bash
# encoder: shipped code path, prints the measured error
python optimize_models.py --frames 16 --out-dir out-t16

# decoders: the transformation is ~15 lines (drop the slices / set starts=4, sort, save);
# replay the T=1 graph frame by frame over the same arrays and compare. The harness used
# here compared 12 frames of every output and both recurrent states.
```
