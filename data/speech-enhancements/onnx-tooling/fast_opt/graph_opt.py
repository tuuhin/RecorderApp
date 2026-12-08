"""Pattern-driven ONNX graph-fusion passes for single-frame (T=1) exports.

Trimmed port of `graph_opt.py` from
https://github.com/suyash-singh101/fast-dpdfnet (Apache-2.0, see `LICENSE` and
`ATTRIBUTION.md` next to this file). Only the generic, reusable passes are kept:

  * `_prune_dead_nodes_and_initializers`
  * `_fuse_split_convs`
  * `_fuse_grouped_linears`
  * `_gemms_to_matmul_add`

Everything else from the upstream module was dropped: the DPDFNet file-level
orchestrator (`optimize_t1_onnx`) and `_fuse_grucells_to_native_gru`. The latter is a
no-op for the DeepFilterNet 3 graphs used here -- they already contain native ONNX
`GRU` nodes with `linear_before_reset=1`, so no `/grucell/` subgraph exists to fold.

Passes are pure functions of the model: each one deep-copies the input and returns a
new `ModelProto`, so they can be run in any order and inspected independently.

Provenance and the list of modifications are documented in `ATTRIBUTION.md`.
"""

from __future__ import annotations

import copy

import numpy as np
import onnx  # noqa: F401  (part of the public contract of the vendored helpers)
from onnx import helper, numpy_helper


def _prune_dead_nodes_and_initializers(model):
    """Drops nodes that do not contribute to any graph output, then their initializers.

    Also clears `value_info`, which keeps the saved graph free of stale inferred shapes
    (they are re-derived by the runtime anyway).
    """
    m = copy.deepcopy(model)
    changed = True
    while changed:
        changed = False
        used = {o.name for o in m.graph.output}
        for n in m.graph.node:
            for inp in n.input:
                if inp:
                    used.add(inp)
        kept = []
        for n in m.graph.node:
            if all(o not in used for o in n.output):
                changed = True
            else:
                kept.append(n)
        del m.graph.node[:]
        m.graph.node.extend(kept)

    used_inits = {inp for n in m.graph.node for inp in n.input if inp}
    kept_inits = [i for i in m.graph.initializer if i.name in used_inits]
    del m.graph.initializer[:]
    m.graph.initializer.extend(kept_inits)
    del m.graph.value_info[:]
    return m


def _fuse_split_convs(model):
    """Folds the DPDFNet `df_conv0` / `df_convp` split convolutions into single convs.

    This pass is name-driven and only matches Ceva-IP/DPDFNet exports
    (`model.enc.df_conv0.1.convs.*`, `model.df_dec.df_convp.1.convs.*`); on any other
    graph it returns an unchanged copy.
    """
    m = copy.deepcopy(model)
    inits = {i.name: numpy_helper.to_array(i) for i in m.graph.initializer}
    new_inits = list(m.graph.initializer)
    new_nodes = []

    has_df_conv0 = (
        "model.enc.df_conv0.1.convs.0.weight" in inits
        and "model.enc.df_conv0.1.convs.1.weight" in inits
    )
    df_conv0_pw_node = next(
        (n for n in m.graph.node if n.name == "/model/enc/df_conv0/df_conv0.2/Conv"), None)

    if has_df_conv0 and df_conv0_pw_node is not None:
        w0 = inits["model.enc.df_conv0.1.convs.0.weight"]
        w1 = inits["model.enc.df_conv0.1.convs.1.weight"]
        w_pw = inits[df_conv0_pw_node.input[1]]
        b_pw_name = df_conv0_pw_node.input[2]

        c_half = w0.shape[0]
        w_block = np.zeros((2 * c_half, 2, w0.shape[2], w0.shape[3]), dtype=np.float32)
        w_block[:c_half, 0] = w0[:, 0]
        w_block[c_half:, 1] = w1[:, 0]
        w_fused = np.einsum("oc,cihw->oihw", w_pw[:, :, 0, 0], w_block).astype(np.float32)
        new_inits.append(numpy_helper.from_array(w_fused, "fast_dpdfnet.df_conv0.weight"))
    else:
        has_df_conv0 = False

    has_df_convp = (
        "model.df_dec.df_convp.1.convs.0.weight" in inits
        and "model.df_dec.df_convp.1.convs.1.weight" in inits
    )
    if has_df_convp:
        wp0 = inits["model.df_dec.df_convp.1.convs.0.weight"]
        wp1 = inits["model.df_dec.df_convp.1.convs.1.weight"]
        wp_fused = np.concatenate([wp0, wp1], axis=0).astype(np.float32)
        new_inits.append(numpy_helper.from_array(wp_fused, "fast_dpdfnet.df_convp.1.weight"))

    for n in m.graph.node:
        if has_df_conv0 and n.name.startswith("/model/enc/df_conv0/df_conv0.1/"):
            continue
        if has_df_conv0 and n.name == "/model/enc/df_conv0/df_conv0.2/Conv":
            new_nodes.append(
                helper.make_node(
                    "Conv",
                    inputs=["/model/enc/df_conv0_buffer/Transpose_1_output_0",
                            "fast_dpdfnet.df_conv0.weight", b_pw_name],
                    outputs=list(n.output),
                    name="/model/enc/df_conv0/FusedConv0",
                    dilations=[1, 1],
                    group=1,
                    kernel_shape=[3, 3],
                    pads=[0, 1, 0, 1],
                    strides=[1, 1],
                )
            )
            continue
        if has_df_convp and n.name.startswith("/model/df_dec/df_convp/df_convp.1/"):
            if n.name == "/model/df_dec/df_convp/df_convp.1/Concat":
                new_nodes.append(
                    helper.make_node(
                        "Conv",
                        inputs=["/model/df_dec/df_convp_buffer/Transpose_1_output_0",
                                "fast_dpdfnet.df_convp.1.weight"],
                        outputs=list(n.output),
                        name="/model/df_dec/df_convp/df_convp.1/GroupedConv",
                        dilations=[1, 1],
                        group=2,
                        kernel_shape=list(wp0.shape[2:]),
                        pads=[0, 0, 0, 0],
                        strides=[1, 1],
                    )
                )
            continue
        new_nodes.append(n)

    del m.graph.node[:]
    m.graph.node.extend(new_nodes)
    del m.graph.initializer[:]
    m.graph.initializer.extend(new_inits)
    return m


def _fuse_grouped_linears(model):
    """Fuses `Split -> G x Gemm -> Concat` subgraphs into one batched 1x1 conv / BMM.

    Aborts (returns an unchanged copy) when the subgraph carries anything other than a
    pure grouped linear: a single consumer per split output, a `Gemm` with static
    weights, and a `Concat` consuming exactly those `Gemm` outputs in order.
    """
    m = copy.deepcopy(model)
    inits = {i.name: numpy_helper.to_array(i) for i in m.graph.initializer}
    new_inits = list(m.graph.initializer)
    nodes = list(m.graph.node)

    out_producer = {o: idx for idx, n in enumerate(nodes) for o in n.output}
    in_consumers: dict[str, list[int]] = {}
    for idx, n in enumerate(nodes):
        for inp in n.input:
            in_consumers.setdefault(inp, []).append(idx)

    remove_indices: set[int] = set()
    replacements: dict[int, list] = {}

    for idx, n in enumerate(nodes):
        if n.op_type != "Split" or len(n.output) < 4:
            continue
        gemm_nodes = []
        valid = True
        for so in n.output:
            cons = in_consumers.get(so, [])
            if len(cons) != 1 or nodes[cons[0]].op_type != "Gemm":
                valid = False
                break
            gn = nodes[cons[0]]
            if gn.input[1] not in inits:
                valid = False
                break
            gemm_nodes.append(gn)
        if not valid:
            continue

        concat_idxs = set()
        for gn in gemm_nodes:
            cons = in_consumers.get(gn.output[0], [])
            if len(cons) != 1 or nodes[cons[0]].op_type != "Concat":
                valid = False
                break
            concat_idxs.add(cons[0])
        if not valid or len(concat_idxs) != 1:
            continue

        c_idx = next(iter(concat_idxs))
        concat_node = nodes[c_idx]
        if list(concat_node.input) != [gn.output[0] for gn in gemm_nodes]:
            continue

        G = len(gemm_nodes)
        ws = [inits[gn.input[1]] for gn in gemm_nodes]
        bs = [inits[gn.input[2]] if len(gn.input) > 2 and gn.input[2] in inits
              else np.zeros((ws[0].shape[0],), np.float32) for gn in gemm_nodes]
        c_out, c_in = ws[0].shape
        if any(w.shape != (c_out, c_in) for w in ws):
            continue

        x_in = n.input[0]
        y_out = concat_node.output[0]
        tag = "fast_gl." + n.name.strip("/").replace("/", ".")

        remove_indices.add(idx)
        for gn in gemm_nodes:
            remove_indices.add(out_producer[gn.output[0]])
        remove_indices.add(c_idx)

        # 1x1 grouped Conv when dimensions are static 2D [1, G*Cin]; 3D BMM otherwise.
        w_mm = np.stack([w.T for w in ws], axis=0).astype(np.float32)  # [G, Cin, Cout]
        b_mm = np.concatenate(bs, axis=0).astype(np.float32)           # [G*Cout]
        sh_in = np.array([-1, G, c_in], dtype=np.int64)
        sh_out = np.array([-1, G * c_out], dtype=np.int64)

        new_inits.extend([
            numpy_helper.from_array(w_mm, f"{tag}.w"),
            numpy_helper.from_array(b_mm, f"{tag}.b"),
            numpy_helper.from_array(sh_in, f"{tag}.sh_in"),
            numpy_helper.from_array(sh_out, f"{tag}.sh_out"),
        ])
        replacements[c_idx] = [
            helper.make_node("Reshape", [x_in, f"{tag}.sh_in"], [f"{tag}.x3"],
                             name=f"{n.name}_ReshIn"),
            helper.make_node("Transpose", [f"{tag}.x3"], [f"{tag}.xg"],
                             name=f"{n.name}_TrIn", perm=[1, 0, 2]),
            helper.make_node("MatMul", [f"{tag}.xg", f"{tag}.w"], [f"{tag}.yg"],
                             name=f"{n.name}_BMM"),
            helper.make_node("Transpose", [f"{tag}.yg"], [f"{tag}.y3"],
                             name=f"{n.name}_TrOut", perm=[1, 0, 2]),
            helper.make_node("Reshape", [f"{tag}.y3", f"{tag}.sh_out"], [f"{tag}.y2"],
                             name=f"{n.name}_ReshOut"),
            helper.make_node("Add", [f"{tag}.y2", f"{tag}.b"], [y_out],
                             name=f"{n.name}_Bias"),
        ]

    new_nodes = []
    for idx, n in enumerate(nodes):
        if idx in replacements:
            new_nodes.extend(replacements[idx])
        elif idx not in remove_indices:
            new_nodes.append(n)

    del m.graph.node[:]
    m.graph.node.extend(new_nodes)
    del m.graph.initializer[:]
    m.graph.initializer.extend(new_inits)
    return m


def _gemms_to_matmul_add(model):
    """Rewrites `Gemm` (with static weights) into `MatMul` + `Add`.

    Needed for per-channel QInt8: ONNX Runtime only applies it to `MatMul`, not `Gemm`.
    Returns the rewritten model and the names of the produced `MatMul` nodes, so a
    caller can restrict quantization to exactly those matrices.
    """
    m = copy.deepcopy(model)
    inits = {i.name: numpy_helper.to_array(i) for i in m.graph.initializer}
    new_inits = list(m.graph.initializer)
    new_nodes = []
    mm_names: list[str] = []
    added_w: set[str] = set()

    for n in m.graph.node:
        if n.op_type == "Gemm" and len(n.input) >= 2 and n.input[1] in inits:
            attrs = {a.name: helper.get_attribute_value(a) for a in n.attribute}
            w = inits[n.input[1]]
            if attrs.get("transB", 0) == 1:
                w = w.T.copy()
            wt_name = n.input[1] + ".mm_T"
            if wt_name not in added_w:
                new_inits.append(numpy_helper.from_array(w.astype(np.float32), wt_name))
                added_w.add(wt_name)
            has_bias = len(n.input) > 2 and bool(n.input[2])
            mm_out = n.output[0] + "_mm_raw" if has_bias else n.output[0]
            mm_node_name = n.name + "_MatMul"
            mm_names.append(mm_node_name)
            new_nodes.append(helper.make_node("MatMul", [n.input[0], wt_name], [mm_out],
                                              name=mm_node_name))
            if has_bias:
                new_nodes.append(helper.make_node("Add", [mm_out, n.input[2]], [n.output[0]],
                                                  name=n.name + "_Bias"))
        else:
            new_nodes.append(n)

    del m.graph.node[:]
    m.graph.node.extend(new_nodes)
    del m.graph.initializer[:]
    m.graph.initializer.extend(new_inits)
    return _prune_dead_nodes_and_initializers(m), mm_names
