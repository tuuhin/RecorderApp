#!/usr/bin/env python3
"""Optimises the prepared DeepFilterNet 3 *streaming* ONNX graphs.

Input is the output of `prepare_models.py` (`enc.onnx`, `erb_dec.onnx`, `df_dec.onnx`,
i.e. already converted to per-frame streaming form). The graphs are **not** re-exported
from PyTorch: they are edited in place, so the streaming interface is preserved
literally -- `state_in_*` inputs, `state_out_*` outputs, the `Slice` nodes that keep the
last time step and the zeroed front-end `Pad` nodes all stay as they are.

What runs (see `fast_opt/graph_opt.py`, a trimmed port of fast-dpdfnet's `graph_opt.py`):

  1. `_fuse_split_convs`          -- DPDFNet-only patterns, no match here (reported);
  2. `_fuse_grouped_linears`      -- Split -> G x Gemm -> Concat, no match here (reported);
  3. `_fold_static_pad_pads`      -- local pass, see below;
  4. `_rewrite_grouped_linears`   -- local pass: Einsum -> batched MatMul (or grouped Conv);
  5. `_prune_dead_nodes_and_initializers` -- drops dead nodes and their initializers;
  6. `_gemms_to_matmul_add`       -- only on the `--quantize` path (needs Gemm nodes);
  7. `_topological_sort`          -- local pass, see below.

`_fold_static_pad_pads` is local, not vendored. The
DeepFilterNet exports compute the `Pad` amount of `df_convp` with a constant subgraph
(`ConstantOfShape -> Concat -> Reshape -> Slice -> Transpose -> Reshape -> Cast`, all of
whose inputs are `Constant`s); it is evaluated once here, written as an initializer and
pruned. The pad values are input-independent, so this is an exact rewrite.

`_rewrite_grouped_linears` is local too. Every `GroupedLinear` in these graphs is exported
as `Einsum "btgi,gih->btgh"`, i.e. `G` independent `[Cin, Cout]` matrices stacked on a
batch axis. `--grouped-linear conv` (default) turns that into a grouped 1x1 `Conv` (the
`(g, i)` pair of the activation is exactly the channel axis, `g*Cin + i`, so no transpose is
needed), `--grouped-linear matmul` into an explicit batched `MatMul`
(`Reshape -> Transpose -> MatMul -> Transpose -> Reshape`). The equation is parsed and only
the provable batched-grouped-linear form is rewritten; anything else is left untouched and
reported. Both forms are exact (verified `max|diff| = 0.0` on every output), but the Conv
form measures faster (~14% on x86, ~5% on an SM-E146B) and is the only one ONNX Runtime 1.32
can quantise per channel -- see `--quantize` below.

`_topological_sort` is local too. `prepare_models.py` appends its last-frame `Slice` nodes
at the end of the graph, behind the consumers of `e0`/`c0`/`emb`/`e3_lastframe`, so all
three shipped streaming graphs fail `onnx.checker` ("nodes in a graph must be
topologically sorted"). ONNX Runtime sorts internally and does not care; the graphs this
script writes are sorted and pass the checker.

Verification (`--verify`, on by default) runs the original and the optimised graph in
ONNX Runtime on the same deterministic inputs -- shapes derived from each graph's own
input metadata and checked against `config.ini` -- and asserts `max |diff| < 1e-4` on
every output. Recurrent states are seeded with small non-zero values, not zeros.

`--quantize` restricts dynamic per-channel `QInt8` to the nodes `_rewrite_grouped_linears`
produced (`nodes_to_quantize`), so the GRUs, the `lsnr`/`df_fc_a` heads and every other
float tensor stay FP32. The quantised file is only written when it actually runs *and*
verifies: on ONNX Runtime 1.32 a 3-D-weight `MatMul` becomes `DynamicQuantizeMatMul`, which
rejects per-channel zero points ("b zero point is not valid"), so the default
`--grouped-linear matmul` run reports that and writes nothing; `--grouped-linear conv`
quantises through `ConvInteger`/`QLinearConv` and does produce a file. Both are measured in
the report (size and `max|diff|`), and neither is shipped today.

Usage:
    python optimize_models.py --model-dir ../src/androidTest/assets/model --out-dir out
    python optimize_models.py --out-dir out --grouped-linear conv     # grouped 1x1 Conv
    python optimize_models.py --out-dir out --quantize
    python optimize_models.py --out-dir out-t16 --frames 16      # enc only, see below

Multi-frame (`--frames T`) export
--------------------------------
The streaming graphs emitted by `prepare_models.py` produce exactly one output frame per
call, because `_keep_last_time_step()` appended `Slice` nodes that drop everything but
the last time step. With `--frames T` (`T > 1`) the graph emits `T` frames per call. Only
`enc.onnx` is implemented (and numerically verified against the T=1 graph replayed frame
by frame, see `prepare_encoder_dynamic`); `erb_dec`/`df_dec` are specified in
`dynamic_t_export.md` and deferred.

For the encoder the transformation is exactly:

  * delete `e0_slice` / `c0_slice` and let their producers (`/erb_conv0/3/Relu` and
    `/df_conv0/4/Relu`) write `e0` / `c0` directly, so those tensors keep all `T` frames;
  * feed `T + 2` frames per input tensor: `feat_erb` `[1, 1, T+2, 32]` and `feat_spec`
    `[1, 2, T+2, 96]`, i.e. the two history frames the caller already keeps for the 3-frame
    window followed by the `T` new frames (`/erb_conv0/1/Conv` and `/df_conv0/1/Conv` are
    the only time-mixing ops -- kernel `[3, 3]`, time pads already zeroed -- so `T+2` in
    gives `T` out);
  * `emb` / `e0..e3` / `c0` / `lsnr` then carry `T` frames (`[1, T, ...]`) and the GRU
    states stay `[1, 1, 256]` (`Y_h` is always one step, whatever `T` is).

No new graph inputs or outputs are added, so the C++ caller only has to hand over a
longer window and stop taking the last frame of every tap.
"""

from __future__ import annotations

import argparse
import collections
import configparser
import copy
import hashlib
import os

import numpy as np
import onnx
import onnxruntime as ort
from onnx import TensorProto, helper, numpy_helper

from fast_opt import graph_opt

GRAPHS = ("enc", "erb_dec", "df_dec")
# Frames of history each streaming graph expects per call (T=1 interface):
# enc sees a 3-frame window (2 history + current), erb_dec takes one frame per tap,
# df_dec sees a 5-frame window (4 history + current).
STREAM_WINDOW = {"enc": 3, "erb_dec": 1, "df_dec": 5}
# How the `Einsum` grouped linears are rewritten: batched MatMul (default) or grouped Conv.
GROUPED_LINEAR_FORMS = ("conv", "matmul")
SEED = 0
TOLERANCE = 1e-4


# --------------------------------------------------------------------------- helpers
def _read_config(model_dir):
    """Reads the `[df]` and `[deepfilternet]` sections of the shipped `config.ini`."""
    path = os.path.join(model_dir, "config.ini")
    if not os.path.exists(path):
        return {}
    parser = configparser.ConfigParser()
    parser.read(path)
    values = {}
    for section in ("df", "deepfilternet"):
        if parser.has_section(section):
            values.update({k: v.strip() for k, v in parser.items(section)})
    return values


def _config_int(config, key, fallback=None):
    try:
        return int(config[key])
    except (KeyError, ValueError):
        if fallback is None:
            raise SystemExit(f"config.ini is missing a usable '{key}'")
        return fallback


def _op_histogram(model):
    return collections.Counter(node.op_type for node in model.graph.node)


def _format_histogram(histogram):
    items = sorted(histogram.items(), key=lambda kv: (-kv[1], kv[0]))
    return ", ".join(f"{op}={count}" for op, count in items)


def _signature(model):
    """Cheap structural fingerprint used to tell whether a pass changed anything."""
    return (
        tuple((node.op_type, node.name) for node in model.graph.node),
        tuple(init.name for init in model.graph.initializer),
    )


def _session(model):
    options = ort.SessionOptions()
    options.intra_op_num_threads = 1
    options.inter_op_num_threads = 1
    options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
    if isinstance(model, onnx.ModelProto):
        model = model.SerializeToString()
    return ort.InferenceSession(model, options, providers=["CPUExecutionProvider"])


# --------------------------------------------------------------- local pass: pad folding
def _producer_map(graph):
    return {output: node for node in graph.node for output in node.output}


def _fold_static_pad_pads(model):
    """Replaces the input-derived `pads` tensor of a `Pad` with a folded initializer.

    Only fires when the producer chain of that tensor consists solely of `Constant`
    nodes and initializers (no graph input, no data tensor): then the pad amounts are a
    compile-time constant, so evaluating the chain once is exact.
    """
    m = copy.deepcopy(model)
    producers = _producer_map(m.graph)
    initializers = {init.name: init for init in m.graph.initializer}
    folded = 0

    for node in m.graph.node:
        if node.op_type != "Pad" or len(node.input) < 2:
            continue
        pads_name = node.input[1]
        if not pads_name or pads_name in initializers:
            continue
        value = _evaluate_constant_subgraph(m, pads_name, producers, initializers)
        if value is None:
            continue
        new_name = (pads_name.strip("/").replace("/", "_") or node.name or "pad") + "_folded"
        init = numpy_helper.from_array(value, new_name)
        m.graph.initializer.append(init)
        initializers[new_name] = init
        node.input[1] = new_name
        folded += 1

    return m if folded else model


def _evaluate_constant_subgraph(model, tensor, producers, initializers):
    """Evaluates `tensor` from its constant-only producer chain, or returns None.

    `tensor` is always the `pads` input of a `Pad` here, so the mini graph declares it as
    int64; the reference evaluator returns the real dtype either way.
    """
    needed, seen, stack = [], set(), [tensor]
    while stack:
        name = stack.pop()
        if name in seen:
            continue
        seen.add(name)
        if name in initializers:
            continue
        node = producers.get(name)
        if node is None:
            return None  # a graph input or a missing tensor -> not constant
        needed.append(node)
        stack.extend(inp for inp in node.input if inp)
    if not needed:
        return None

    # Keep the nodes in their original order so the mini graph stays topologically sorted.
    needed_ids = {id(node) for node in needed}
    nodes = [node for node in model.graph.node if id(node) in needed_ids]
    used = {inp for node in nodes for inp in node.input if inp in initializers}
    mini = helper.make_model(
        helper.make_graph(nodes, "const-fold", [], [
            helper.make_tensor_value_info(tensor, TensorProto.INT64, None)]),
        opset_imports=list(model.opset_import))
    mini.graph.initializer.extend(initializers[name] for name in sorted(used))

    # Uses the reference evaluator: the chain has no inputs, so one run yields the value.
    try:
        from onnx.reference import ReferenceEvaluator

        return np.asarray(ReferenceEvaluator(mini).run(None, {})[0])
    except Exception as exc:  # pragma: no cover - defensive, reported to the caller
        print(f"    ! could not fold {tensor!r}: {exc}")
        return None


def _topological_sort(model):
    """Sorts the nodes so every consumer follows its producer (ONNX checker requirement).

    The streaming graphs from `prepare_models.py` append their last-frame `Slice` nodes at
    the end of the node list while the consumers sit earlier, so the shipped files are not
    topologically sorted; ONNX Runtime tolerates that, stricter runtimes/tools do not. The
    sort is stable and only reorders nodes -- edges, names and semantics are untouched.
    """
    m = copy.deepcopy(model)
    available = {value.name for value in m.graph.input}
    available.update(value.name for value in m.graph.initializer)
    pending = list(m.graph.node)
    ordered = []
    while pending:
        ready = [node for node in pending
                 if all(inp in available for inp in node.input if inp)]
        if not ready:
            unresolved = ", ".join(sorted({inp for node in pending for inp in node.input
                                           if inp and inp not in available})[:4])
            raise SystemExit(f"graph is not sortable (cyclic or dangling: {unresolved})")
        for node in ready:
            available.update(node.output)
        ordered.extend(ready)
        ready_ids = {id(node) for node in ready}
        pending = [node for node in pending if id(node) not in ready_ids]

    if [id(node) for node in ordered] == [id(node) for node in m.graph.node]:
        return model
    del m.graph.node[:]
    m.graph.node.extend(ordered)
    return m


# ----------------------------------------------------------------- grouped linears (Einsum)
def _parse_grouped_linear(equation):
    """Returns the number of batch labels if `equation` is a batched grouped linear.

    The accepted form is `p...g i, g i h -> p...g h`: an arbitrary batch prefix `p` kept in
    order, one group label `g` that is threaded through the weight's batch axis and survives
    into the output, exactly one contracted label `i`, and one free output label `h`. That
    is a stack of `G` independent `[Cin, Cout]` matrices, i.e. a batched matmul.

    Anything the rewrite cannot prove equivalent returns None: ellipsis, sums over several
    labels, repeated labels (diagonals), a reordered or folded batch prefix, an output that
    drops or adds batch labels, a rank-2 weight, and so on.
    """
    equation = equation.replace(" ", "")
    if "->" not in equation or "..." in equation:
        return None
    operands, output = equation.split("->", 1)
    operands = operands.split(",")
    if len(operands) != 2:
        return None
    left, right = operands
    if len(right) != 3:
        return None
    group, contracted, free = right
    if len(left) < 3 or left[-2:] != right[:2]:
        return None
    prefix = left[:-2]
    if len(output) != len(left) or output[:-2] != prefix:
        return None
    if output[-2:] != right[0] + right[2]:
        return None
    if len(set(left)) != len(left) or len(set(right)) != len(right):
        return None  # repeated label inside an operand -> diagonal, not a matmul
    if contracted in output or left.count(contracted) != 1:
        return None  # the contracted label must be summed away exactly once
    if set(output) != set(prefix) | {group, free}:
        return None
    if group in prefix or free in prefix or contracted in prefix:
        return None  # a batch label may not double as group/output/contracted label
    return len(prefix)


def _rewrite_grouped_linears(model, form):
    """Rewrites `Einsum` batched grouped linears into `MatMul` or grouped `Conv` subgraphs.

    `form="matmul"`: Reshape `[P.., G, Cin]` -> `[-1, G, Cin]`, one transpose to make the
    group the batch axis, one batched `MatMul` with the original 3-D weight, one transpose
    back, one reshape to `[P.., G, Cout]`. The output shape is rebuilt from `Shape(input)`
    so no assumption about the batch dimensions is needed.

    `form="conv"`: the `(g, i)` pair of the activation *is* the channel axis of a grouped
    1x1 convolution (`g*Cin + i`), so no transpose is needed: reshape to
    `[-1, G*Cin, 1, 1]`, `Conv(group=G)`, reshape back to `[P.., G, Cout]`. The weight is
    re-arranged to `[G*Cout, Cin, 1, 1]` (same element count).

    Both forms are exactly equal to the `Einsum` (the contraction order is unchanged);
    `optimize_models.py --verify` checks that on every output.

    Returns `(model, rewritten_node_names, declined)` where `declined` holds
    `(node_name, reason)` for Einsums that were left untouched.
    """
    if form not in GROUPED_LINEAR_FORMS:
        raise SystemExit(f"unknown grouped-linear form {form!r}")
    m = copy.deepcopy(model)
    initializers = {init.name: init for init in m.graph.initializer}
    rewritten, declined = [], []
    nodes, added = [], []

    for node in m.graph.node:
        if node.op_type != "Einsum":
            nodes.append(node)
            continue
        equation = next((a.s.decode() for a in node.attribute if a.name == "equation"), None)
        rank = _parse_grouped_linear(equation) if equation else None
        weight = initializers.get(node.input[1]) if len(node.input) > 1 else None
        if rank is None:
            declined.append((node.name, f"equation {equation!r} is not a batched grouped linear"))
            nodes.append(node)
            continue
        if weight is None:
            declined.append((node.name, "weight is not an initializer"))
            nodes.append(node)
            continue
        array = numpy_helper.to_array(weight)
        if array.ndim != 3:
            declined.append((node.name, f"weight rank {array.ndim} != 3"))
            nodes.append(node)
            continue

        group, cin, cout = array.shape
        source, output = node.input[0], node.output[0]
        tag = "gl." + node.name.strip("/").replace("/", ".")
        # Output shape: the batch prefix of the input followed by the static tail.
        dims = tag + ".dims"
        batch = tag + ".batch"
        tail_name = tag + ".tail"
        oshape = tag + ".oshape"
        added += [
            numpy_helper.from_array(np.array([0], np.int64), tag + ".sl_starts"),
            numpy_helper.from_array(np.array([rank], np.int64), tag + ".sl_ends"),
            numpy_helper.from_array(np.array([0], np.int64), tag + ".sl_axes"),
            numpy_helper.from_array(np.array([group, cout], np.int64), tail_name),
        ]
        nodes.append(helper.make_node("Shape", [source], [dims], name=node.name + "_Shape"))
        nodes.append(helper.make_node(
            "Slice", [dims, tag + ".sl_starts", tag + ".sl_ends", tag + ".sl_axes"],
            [batch], name=node.name + "_BatchShape"))
        nodes.append(helper.make_node("Concat", [batch, tail_name], [oshape],
                                      name=node.name + "_OutShape", axis=0))

        if form == "matmul":
            shape_in = tag + ".shape_in"
            added.append(numpy_helper.from_array(np.array([-1, group, cin], np.int64), shape_in))
            nodes.append(helper.make_node("Reshape", [source, shape_in], [tag + ".x3"],
                                          name=node.name + "_ReshapeIn"))
            nodes.append(helper.make_node("Transpose", [tag + ".x3"], [tag + ".xg"],
                                          name=node.name + "_TransposeIn", perm=[1, 0, 2]))
            nodes.append(helper.make_node("MatMul", [tag + ".xg", node.input[1]],
                                          [tag + ".yg"], name=node.name + "_MatMul"))
            nodes.append(helper.make_node("Transpose", [tag + ".yg"], [tag + ".y3"],
                                          name=node.name + "_TransposeOut", perm=[1, 0, 2]))
            nodes.append(helper.make_node("Reshape", [tag + ".y3", oshape], [output],
                                          name=node.name + "_ReshapeOut"))
        else:
            shape_in = tag + ".shape_in"
            conv_weight = tag + ".weight"
            added += [
                numpy_helper.from_array(np.array([-1, group * cin, 1, 1], np.int64), shape_in),
                numpy_helper.from_array(
                    np.ascontiguousarray(np.transpose(array, (0, 2, 1))).reshape(
                        group * cout, cin, 1, 1).astype(np.float32), conv_weight),
            ]
            nodes.append(helper.make_node("Reshape", [source, shape_in], [tag + ".x4"],
                                          name=node.name + "_ReshapeIn"))
            nodes.append(helper.make_node(
                "Conv", [tag + ".x4", conv_weight], [tag + ".y4"], name=node.name + "_GroupedConv",
                group=group, kernel_shape=[1, 1], pads=[0, 0, 0, 0], strides=[1, 1],
                dilations=[1, 1]))
            nodes.append(helper.make_node("Reshape", [tag + ".y4", oshape], [output],
                                          name=node.name + "_ReshapeOut"))
        rewritten.append(node.name)

    if not rewritten:
        return model, [], declined
    del m.graph.node[:]
    m.graph.node.extend(nodes)
    m.graph.initializer.extend(added)
    return m, rewritten, declined


# ------------------------------------------------------------------------- the pipeline
def optimize_graph(model, quantize, grouped_linear=GROUPED_LINEAR_FORMS[0]):
    """Runs the pass chain; returns (model, fired, skipped, quant_targets).

    `quant_targets` maps an op type to the node names the `--quantize` step may turn into
    QInt8 (only the matmuls/convs produced by the rewrites below, so nothing else changes
    precision).
    """
    fired, skipped = [], []
    quant_targets = {}

    def run(label, pass_fn, reason):
        nonlocal model
        candidate = pass_fn(model)
        if _signature(candidate) != _signature(model):
            model = candidate
            fired.append(label)
        else:
            skipped.append((label, reason))

    run("fuse_split_convs", graph_opt._fuse_split_convs,
        "no DPDFNet split-conv initializers (model.enc.df_conv0.1.convs.*)")
    run("fuse_grouped_linears", graph_opt._fuse_grouped_linears,
        "no Split -> G x Gemm -> Concat subgraph (grouped linears are exported as Einsum)")
    run("fold_static_pad_pads", _fold_static_pad_pads,
        "no Pad with an input-derived pads tensor")

    candidate, rewritten, declined = _rewrite_grouped_linears(model, grouped_linear)
    if rewritten:
        model = candidate
        fired.append(f"einsum_to_{grouped_linear} x{len(rewritten)}")
        marker = "_MatMul" if grouped_linear == "matmul" else "_GroupedConv"
        op_type = "MatMul" if grouped_linear == "matmul" else "Conv"
        quant_targets[op_type] = [n.name for n in model.graph.node
                                  if n.op_type == op_type and n.name.endswith(marker)]
    else:
        skipped.append((f"einsum_to_{grouped_linear}",
                        declined[0][1] if declined else "no Einsum node in the graph"))
    skipped.extend((f"einsum:{name}", reason) for name, reason in declined)

    run("prune_dead_nodes_and_initializers", graph_opt._prune_dead_nodes_and_initializers,
        "nothing dead to remove")

    # Last structural pass, and only for the QInt8 path: it also prunes internally, which
    # is a no-op here because the explicit prune above already ran.
    if quantize:
        candidate, matmul_names = graph_opt._gemms_to_matmul_add(model)
        model = candidate
        if matmul_names:
            fired.append("gemms_to_matmul_add")
            quant_targets.setdefault("MatMul", []).extend(matmul_names)
        else:
            skipped.append(("gemms_to_matmul_add", "no Gemm nodes (already MatMul + Add)"))
    else:
        skipped.append(("gemms_to_matmul_add", "only used on the --quantize path"))

    run("topological_sort", _topological_sort, "already topologically sorted")
    return model, fired, skipped, quant_targets


def _stamp_metadata(model, original, source_path, fired):
    """Restores the upstream metadata and records what produced this file."""
    del model.metadata_props[:]
    model.metadata_props.extend(copy.deepcopy(original.metadata_props))
    with open(source_path, "rb") as handle:
        digest = hashlib.sha256(handle.read()).hexdigest()
    for key, value in (
        ("dfn_optimizer", "optimize_models.py"),
        ("dfn_optimizer_passes", ",".join(fired) if fired else "none"),
        ("dfn_optimizer_source_sha256", digest),
    ):
        entry = model.metadata_props.add()
        entry.key, entry.value = key, value


# --------------------------------------------------------------------------- verification
def _input_shapes(model, window):
    """Derives concrete input shapes from the graph's own input metadata."""
    shapes = {}
    for value_info in model.graph.input:
        dims = []
        for dim in value_info.type.tensor_type.shape.dim:
            if dim.HasField("dim_value") and dim.dim_value > 0:
                dims.append(dim.dim_value)
            elif dim.dim_param:
                dims.append(window)  # every symbolic input dim is the time axis
            else:
                raise SystemExit(f"cannot derive a shape for input {value_info.name!r}")
        shapes[value_info.name] = tuple(dims)
    return shapes


def _check_against_config(name, shapes, config):
    """Cross-checks the derived shapes against `config.ini`; returns the values used."""
    nb_erb = _config_int(config, "nb_erb", 32)
    nb_df = _config_int(config, "nb_df", 96)
    conv_ch = _config_int(config, "conv_ch", 64)
    hidden = _config_int(config, "emb_hidden_dim", 256)
    df_hidden = _config_int(config, "df_hidden_dim", 256)

    def expect(tensor, shape, axis, size, label):
        if shape[axis] != size:
            raise SystemExit(
                f"{name}: {tensor} axis {axis} is {shape[axis]}, expected {label}={size}")

    for tensor, shape in shapes.items():
        if tensor.startswith("state_in_"):
            expect(tensor, shape, 0, 1, "batch")
            expect(tensor, shape, 1, 1, "state steps")
            expect(tensor, shape, len(shape) - 1, hidden if name != "df_dec" else df_hidden,
                   "GRU hidden size")
        elif name == "enc":
            if tensor == "feat_erb":
                expect(tensor, shape, 1, 1, "channel")
                expect(tensor, shape, 3, nb_erb, "nb_erb")
            elif tensor == "feat_spec":
                expect(tensor, shape, 1, 2, "real+imag")
                expect(tensor, shape, 3, nb_df, "nb_df")
        elif name == "erb_dec":
            if tensor == "emb":
                expect(tensor, shape, 2, 512, "embedding width")
            else:
                expect(tensor, shape, 1, conv_ch, "conv_ch")
        elif name == "df_dec":
            if tensor == "emb":
                expect(tensor, shape, 2, 512, "embedding width")
            elif tensor == "c0":
                expect(tensor, shape, 1, conv_ch, "conv_ch")
                expect(tensor, shape, 3, nb_df, "nb_df")
    return {"nb_erb": nb_erb, "nb_df": nb_df, "conv_ch": conv_ch, "hidden": hidden}


def _make_feeds(shapes, seed=SEED):
    """Deterministic pseudo-random inputs; states get small, non-zero realistic values."""
    rng = np.random.RandomState(seed)
    feeds = {}
    for tensor, shape in sorted(shapes.items()):
        if tensor.startswith("state_in_"):
            feeds[tensor] = (0.2 * np.tanh(rng.randn(*shape))).astype(np.float32)
        elif tensor.startswith("feat_erb"):
            feeds[tensor] = (0.5 * rng.randn(*shape)).astype(np.float32)
        elif tensor.startswith("feat_spec"):
            feeds[tensor] = (0.5 * rng.randn(*shape)).astype(np.float32)
        else:
            feeds[tensor] = (0.3 * rng.randn(*shape)).astype(np.float32)
    return feeds


def verify_equivalence(reference, candidate, shapes, seed=SEED):
    """Compares every output of both graphs on identical deterministic inputs."""
    feeds = _make_feeds(shapes, seed)
    ref_session = _session(reference)
    got_session = _session(candidate)
    if [o.name for o in ref_session.get_outputs()] != [o.name for o in got_session.get_outputs()]:
        raise SystemExit("optimised graph does not expose the same outputs")
    reference_outputs = ref_session.run(None, feeds)
    candidate_outputs = got_session.run(None, feeds)
    worst = 0.0
    per_output = {}
    for output, want, got in zip(ref_session.get_outputs(), reference_outputs,
                                 candidate_outputs):
        if np.asarray(want).shape != np.asarray(got).shape:
            raise SystemExit(f"{output.name}: shape {np.asarray(got).shape} != "
                             f"{np.asarray(want).shape}")
        error = float(np.abs(np.asarray(want, np.float64)
                             - np.asarray(got, np.float64)).max()) if np.asarray(want).size else 0.0
        per_output[output.name] = error
        worst = max(worst, error)
    return worst, per_output


# ------------------------------------------------------------------- multi-frame encoder
def prepare_encoder_dynamic(model, frames, grouped_linear=GROUPED_LINEAR_FORMS[0]):
    """Removes the `e0`/`c0` last-frame slices so the encoder emits `frames` steps.

    Everything else -- the GRU state plumbing, the zeroed front-end pads and the shape
    chains -- is left untouched; see the module docstring for the calling convention
    (`T + 2` frames in, `T` frames out).
    """
    if frames < 2:
        raise SystemExit("--frames must be at least 2")
    m = copy.deepcopy(model)
    producers = _producer_map(m.graph)
    for public in ("e0", "c0"):
        node = next((n for n in m.graph.node if n.name == f"{public}_slice"), None)
        if node is None:
            raise SystemExit(f"{public}: expected the streaming Slice node {public}_slice")
        source = node.input[0]
        producer = producers.get(source)
        if producer is None:
            raise SystemExit(f"{public}: no producer for {source!r}")
        for index, output in enumerate(producer.output):
            if output == source:
                producer.output[index] = public
        m.graph.node.remove(node)

    optimized, fired, skipped, _ = optimize_graph(m, quantize=False,
                                                  grouped_linear=grouped_linear)
    return optimized, fired, skipped


def verify_dynamic_encoder(static_model, dynamic_model, frames, config, seed=SEED):
    """Replays the T=1 encoder frame by frame and compares it with one T>1 call."""
    nb_erb = _config_int(config, "nb_erb", 32)
    nb_df = _config_int(config, "nb_df", 96)
    history = STREAM_WINDOW["enc"] - 1
    steps = frames
    total = steps + history

    rng = np.random.RandomState(seed)
    erb = (0.5 * rng.randn(1, 1, total, nb_erb)).astype(np.float32)
    spec = (0.5 * rng.randn(1, 2, total, nb_df)).astype(np.float32)
    state = (0.2 * np.tanh(rng.randn(1, 1, 256))).astype(np.float32)

    static_session = _session(static_model)
    dynamic_session = _session(dynamic_model)
    static_outputs = [o.name for o in static_session.get_outputs()]
    dynamic_outputs = [o.name for o in dynamic_session.get_outputs()]

    worst = 0.0
    collected = collections.defaultdict(list)
    current = state
    for step in range(steps):
        window = slice(step, step + history + 1)
        out = dict(zip(static_outputs, static_session.run(None, {
            "feat_erb": erb[:, :, window, :],
            "feat_spec": spec[:, :, window, :],
            "state_in_0": current,
        })))
        current = out["state_out_0"]
        for name, value in out.items():
            if name != "state_out_0":
                collected[name].append(np.asarray(value))

    dynamic = dict(zip(dynamic_outputs, dynamic_session.run(None, {
        "feat_erb": erb,
        "feat_spec": spec,
        "state_in_0": state,
    })))
    for name, chunks in collected.items():
        want = np.concatenate(chunks, axis=2 if np.asarray(chunks[0]).ndim == 4 else 1)
        got = np.asarray(dynamic[name])
        if want.shape != got.shape:
            raise SystemExit(f"dynamic encoder {name}: shape {got.shape} != {want.shape}")
        worst = max(worst, float(np.abs(want - got).max()))
    worst = max(worst, float(np.abs(np.asarray(dynamic["state_out_0"])
                                    - current).max()))
    return worst


# ---------------------------------------------------------------------------------- main
def _save(model, path):
    onnx.checker.check_model(model)
    onnx.save(model, path)


def optimize_static(name, model_dir, out_dir, config, quantize, verify, seed,
                    grouped_linear=GROUPED_LINEAR_FORMS[0]):
    """Optimises one T=1 streaming graph, verifies it and prints the report."""
    src = os.path.join(model_dir, name + ".onnx")
    original = onnx.load(src)
    print(f"\n{name}: {len(original.graph.node)} nodes, "
          f"{len(original.graph.initializer)} initializers, {os.path.getsize(src)} B")
    print(f"  ops before: {_format_histogram(_op_histogram(original))}")

    optimized, fired, skipped, quant_targets = optimize_graph(original, quantize, grouped_linear)
    _stamp_metadata(optimized, original, src, fired)
    out_path = os.path.join(out_dir, name + ".onnx")
    _save(optimized, out_path)

    print(f"  ops after:  {_format_histogram(_op_histogram(optimized))}")
    print(f"  nodes {len(original.graph.node)} -> {len(optimized.graph.node)}, "
          f"initializers {len(original.graph.initializer)} -> "
          f"{len(optimized.graph.initializer)}, "
          f"{os.path.getsize(src)} -> {os.path.getsize(out_path)} B")
    print(f"  fired:   {', '.join(fired) if fired else 'none'}")
    for label, reason in skipped:
        print(f"  skipped: {label} ({reason})")

    shapes = _input_shapes(original, STREAM_WINDOW[name])
    _check_against_config(name, shapes, config)
    if verify:
        worst, per_output = verify_equivalence(original, optimized, shapes, seed)
        detail = ", ".join(f"{key}={value:.1e}" for key, value in per_output.items())
        status = "ok" if worst < TOLERANCE else "FAILED"
        print(f"  verify: max|original-optimised| = {worst:.3e} ({status}) [{detail}]")
        if worst >= TOLERANCE:
            raise SystemExit(f"{name}: optimised graph does not match the original")

    if quantize:
        _quantize(src, out_path, original, quant_targets, shapes, fired, verify, seed)


def optimize_dynamic_encoder(model_dir, out_dir, frames, config, verify, seed,
                             grouped_linear=GROUPED_LINEAR_FORMS[0]):
    """Exports and verifies the multi-frame encoder (the only T>1 graph implemented)."""
    src = os.path.join(model_dir, "enc.onnx")
    original = onnx.load(src)
    print(f"\nenc ({frames} frames): {len(original.graph.node)} nodes, "
          f"{os.path.getsize(src)} B")

    dynamic, fired, skipped = prepare_encoder_dynamic(original, frames, grouped_linear)
    _stamp_metadata(dynamic, original, src, fired + [f"frames={frames}"])
    out_path = os.path.join(out_dir, f"enc_t{frames}.onnx")
    _save(dynamic, out_path)
    print(f"  nodes {len(original.graph.node)} -> {len(dynamic.graph.node)}, "
          f"{os.path.getsize(src)} -> {os.path.getsize(out_path)} B -> "
          f"{os.path.basename(out_path)}")
    print(f"  fired:   {', '.join(fired) if fired else 'none'}")
    for label, reason in skipped:
        print(f"  skipped: {label} ({reason})")
    print(f"  interface: {frames} + {STREAM_WINDOW['enc'] - 1} frames in "
          f"(history + new), {frames} frames out")

    if verify:
        error = verify_dynamic_encoder(original, dynamic, frames, config, seed)
        status = "ok" if error < TOLERANCE else "FAILED"
        print(f"  verify: max|one T={frames} call - {frames} replays of T=1| = "
              f"{error:.3e} ({status})")
        if error >= TOLERANCE:
            raise SystemExit("multi-frame encoder does not match the T=1 replay")


def _quantize(src, fp32_path, original, quant_targets, shapes, fired, verify, seed):
    """Per-channel QInt8 on the rewritten grouped-linears, and on nothing else."""
    from onnxruntime.quantization import QuantType, quantize_dynamic

    names = [name for op_names in quant_targets.values() for name in op_names]
    if not names:
        print("  quantize: 0 eligible nodes -- skipped. Nothing was rewritten into a "
              "quantisable MatMul/Conv, so there is no weight to turn into QInt8.")
        return

    op_types = sorted(quant_targets)
    quantized_path = fp32_path.replace(".onnx", ".qint8.onnx")
    quantize_dynamic(model_input=fp32_path, model_output=quantized_path,
                     op_types_to_quantize=op_types, nodes_to_quantize=names,
                     per_channel=True, weight_type=QuantType.QInt8)
    quantized = onnx.load(quantized_path)
    _stamp_metadata(quantized, original, src,
                    fired + [f"quantize_dynamic/{'+'.join(op_types)}/QInt8"])

    summary = (f"  quantize: {len(names)} node(s) [{'/'.join(op_types)}], "
               f"{os.path.getsize(fp32_path)} -> {os.path.getsize(quantized_path)} B")
    # The smoke test is unconditional: a quantised file that ONNX Runtime cannot execute
    # is never written, whether or not --verify was asked for.
    try:
        worst, per_output = verify_equivalence(original, quantized, shapes, seed)
    except Exception as exc:
        os.remove(quantized_path)
        first = str(exc).splitlines()[0][:160]
        print(f"{summary}\n  quantize: NOT WRITTEN -- the quantised graph cannot run "
              f"on this ONNX Runtime: {first}")
        _quantize_diagnostic(fp32_path, original, shapes, seed, op_types, names)
        return

    _save(quantized, quantized_path)
    if verify:
        detail = ", ".join(f"{key}={value:.1e}" for key, value in per_output.items())
        print(f"{summary}\n  quantize verify: max|FP32 - QInt8| = {worst:.3e} [{detail}]")
    else:
        print(f"{summary} (runs; drift not measured, --no-verify)")


def _quantize_diagnostic(fp32_path, original, shapes, seed, op_types, names):
    """Measures the coarse (per-tensor) fallback so the report says why it is not used."""
    from onnxruntime.quantization import QuantType, quantize_dynamic

    diagnostic_path = fp32_path.replace(".onnx", ".qint8_pertensor.onnx")
    quantize_dynamic(model_input=fp32_path, model_output=diagnostic_path,
                     op_types_to_quantize=op_types, nodes_to_quantize=names,
                     per_channel=False, weight_type=QuantType.QInt8)
    try:
        diagnostic = onnx.load(diagnostic_path)
        worst, per_output = verify_equivalence(original, diagnostic, shapes, seed)
        detail = ", ".join(f"{key}={value:.1e}" for key, value in per_output.items())
        print(f"  quantize diagnostic (per-tensor, NOT shipped): "
              f"{os.path.getsize(fp32_path)} -> {os.path.getsize(diagnostic_path)} B, "
              f"max|FP32 - QInt8| = {worst:.3e} [{detail}]")
    except Exception as exc:
        first = str(exc).splitlines()[0][:120]
        print(f"  quantize diagnostic (per-tensor, NOT shipped): unusable too ({first})")
    finally:
        if os.path.exists(diagnostic_path):
            os.remove(diagnostic_path)


def main():
    parser = argparse.ArgumentParser(
        description="Fuse and prune the streaming DeepFilterNet 3 ONNX graphs.")
    parser.add_argument("--model-dir", default=os.path.join(
        os.path.dirname(os.path.abspath(__file__)), "..", "src", "androidTest", "assets",
        "model"), help="directory with enc.onnx / erb_dec.onnx / df_dec.onnx + config.ini")
    parser.add_argument("--out-dir", default=os.path.join(
        os.path.dirname(os.path.abspath(__file__)), "optimized"),
        help="where the optimised graphs are written (never the input directory)")
    parser.add_argument("--quantize", action="store_true",
                        help="also emit per-channel QInt8 weights for the rewritten grouped "
                             "linears (*.qint8.onnx); skipped when the result cannot run")
    parser.add_argument("--grouped-linear", choices=GROUPED_LINEAR_FORMS,
                        default=GROUPED_LINEAR_FORMS[0],
                        help="rewrite the Einsum grouped linears as a batched MatMul "
                             "(default) or as a grouped 1x1 Conv")
    parser.add_argument("--verify", action=argparse.BooleanOptionalAction, default=True,
                        help="check the optimised graph against the input (default: on)")
    parser.add_argument("--frames", type=int, default=1,
                        help="frames per call for the encoder (>1 exports enc only)")
    parser.add_argument("--seed", type=int, default=SEED,
                        help="numpy seed for the verification inputs")
    args = parser.parse_args()

    if os.path.abspath(args.model_dir) == os.path.abspath(args.out_dir):
        raise SystemExit("--out-dir must differ from --model-dir (the inputs are read-only)")
    os.makedirs(args.out_dir, exist_ok=True)
    config = _read_config(args.model_dir)
    if config:
        print(f"config: nb_erb={config.get('nb_erb')} nb_df={config.get('nb_df')} "
              f"conv_ch={config.get('conv_ch')} hidden={config.get('emb_hidden_dim')}")
    print(f"grouped linears: Einsum -> {args.grouped_linear}")

    if args.frames > 1:
        optimize_dynamic_encoder(args.model_dir, args.out_dir, args.frames, config,
                                 args.verify, args.seed, args.grouped_linear)
        for name in GRAPHS:
            if name != "enc":
                print(f"\n{name}: deferred -- the multi-frame export is specified in "
                      f"dynamic_t_export.md; only the encoder is implemented")
        return

    for name in GRAPHS:
        optimize_static(name, args.model_dir, args.out_dir, config, args.quantize,
                        args.verify, args.seed, args.grouped_linear)

    print(f"\nwrote {', '.join(name + '.onnx' for name in GRAPHS)} to {args.out_dir}")


if __name__ == "__main__":
    main()
