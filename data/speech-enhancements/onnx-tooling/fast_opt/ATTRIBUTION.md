# Attribution — `fast_opt/graph_opt.py`

## Origin

- Upstream project: **fast-dpdfnet** — <https://github.com/suyash-singh101/fast-dpdfnet>
- Upstream file: `src/fast_dpdfnet/graph_opt.py`
- Upstream license: **Apache License 2.0** (copied verbatim to `fast_opt/LICENSE`)
- Copyright: the upstream `LICENSE` is the unmodified Apache-2.0 text and carries no
  per-file copyright header; the passes are used as published in that repository.

Only **code** is reused. No model weights from that project are used, and this module
ships nothing derived from Ceva-IP's DPDFNet models: the graphs it processes are
DeepFilterNet 3 (MIT/Apache-2.0, Rikorose/DeepFilterNet) exported to ONNX.

## What this port contains

The passes were copied with their logic intact:

| Function                              | Status in this port                                                   |
|---------------------------------------|-----------------------------------------------------------------------|
| `_prune_dead_nodes_and_initializers`  | ported verbatim                                                       |
| `_fuse_split_convs`                   | ported verbatim (name-driven; only matches DPDFNet exports)           |
| `_fuse_grouped_linears`               | ported verbatim                                                       |
| `_gemms_to_matmul_add`                | ported verbatim                                                       |

## What was changed

- **Removed** `optimize_t1_onnx()`, the upstream orchestrator. It hard-codes the DPDFNet
  file layout, its `metadata_props` handling and its quantisation policy; ours lives in
  `../optimize_models.py` instead.
- **Removed** `_fuse_grucells_to_native_gru()`. It folds unrolled `*_cell`/`/grucell/`
  subgraphs into native ONNX `GRU` nodes. Verified to be a no-op for the DeepFilterNet 3
  graphs used here: they contain native ONNX `GRU` nodes with `linear_before_reset=1`
  already (no node name in any of `enc`, `erb_dec`, `df_dec` contains `/grucell/`), so
  there is nothing to fold. It is also unsafe for the streaming graphs, whose GRU
  `initial_h`/`Y_h` are the `state_in_*`/`state_out_*` interface.
- **Imports** were hoisted to module scope (`onnx`, `helper`, `numpy_helper`) instead of
  being repeated inside every function. No behavioural change.
- **Formatting only**: two lines that exceeded the repository's 120-column limit were
  wrapped, and a docstring was added per pass. The expressions are unchanged.
- **Return type** of `_gemms_to_matmul_add` is unchanged (`(model, matmul_node_names)`);
  the tuple is what lets the caller restrict QInt8 quantisation to those matrices.

Nothing else was rewritten, softened or extended; the passes are still "all or nothing"
on their pattern match and return an unchanged copy when a graph does not match.

## Files

- `LICENSE` — upstream Apache-2.0 license text, unmodified.
- `graph_opt.py` — the trimmed port described above.
