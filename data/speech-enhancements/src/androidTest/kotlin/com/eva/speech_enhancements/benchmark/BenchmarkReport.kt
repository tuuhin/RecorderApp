package com.eva.speech_enhancements.benchmark

import android.os.Build
import android.util.Log
import java.io.File
import java.time.Instant
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal const val BENCHMARK_TAG = "DFN_BENCH"
internal const val BENCHMARK_FILE_NAME = "dfn_benchmark.json"
internal const val BENCHMARK_STATUS_OK = "ok"

private const val NANOS_PER_SECOND = 1_000_000_000.0
private const val NANOS_PER_MILLI = 1_000_000.0
private const val BYTES_PER_MEBIBYTE = 1024.0 * 1024.0
private const val NO_VALUE = "-"
private const val ROW_FORMAT = "DFN_BENCH %-28s %-8s %7s %10s %8s %10s %8s %10s  %s"

private val benchmarkJson = Json {
    prettyPrint = true
    prettyPrintIndent = "  "
}

/** Wall-clock time and work-thread CPU time of a single enhanced pass. */
internal data class BenchmarkPass(
    val wallNanos: Long,
    val cpuNanos: Long,
)

/** One row of the chunk-size sweep; [cold] is null when the configuration could not run. */
internal data class BenchmarkRow(
    val label: String,
    val chunkSamples: Int,
    val chunkFrames: Int,
    val forwardLooking: Boolean,
    val cold: BenchmarkPass?,
    val warm: List<BenchmarkPass>,
    val outputSamples: Int,
    val status: String = BENCHMARK_STATUS_OK,
) {
    val meanWarmWallNanos: Double
        get() = meanNanos(warm.map { it.wallNanos })

    val meanWarmCpuNanos: Long?
        get() {
            val cpu = warm.map { it.cpuNanos }.filter { it >= 0L }
            return if (cpu.isEmpty()) null else meanNanos(cpu).toLong()
        }
}

internal data class BenchmarkMeta(
    val clipName: String,
    val sampleRate: Int,
    val clipSamples: Int,
    val latencySamples: Int,
    val modelFileSizes: Map<String, Long>,
    val warmPasses: Int,
    val chunkFrames: List<Int>,
) {
    val modelBytes: Long get() = modelFileSizes.values.sum()

    val modelFiles: Int get() = modelFileSizes.size
}

/**
 * Formats the sweep as a logcat table and writes the JSON the CI artifact carries. The JSON keys
 * mirror the host-side `dfn_bench` report so both files can be read by the same tooling.
 */
internal class BenchmarkReport(
    private val meta: BenchmarkMeta,
    private val rows: List<BenchmarkRow>,
) {

    val audioSeconds: Double = meta.clipSamples.toDouble() / meta.sampleRate

    /** Audio seconds processed per wall second: 1.0 is realtime, 10.0 is ten times faster. */
    fun realtimeFactor(wallNanos: Double): Double =
        if (wallNanos <= 0.0) 0.0 else audioSeconds / (wallNanos / NANOS_PER_SECOND)

    fun table(): List<String> = buildList {
        add(
            String.format(
                Locale.ROOT,
                "DFN_BENCH clip=%s %.2fs rate=%dHz latency=%dsmp model=%.2fMiB/%d files warm=%d",
                meta.clipName,
                audioSeconds,
                meta.sampleRate,
                meta.latencySamples,
                meta.modelBytes / BYTES_PER_MEBIBYTE,
                meta.modelFiles,
                meta.warmPasses,
            ),
        )
        add("DFN_BENCH cold = first pass on a fresh instance (no model load), warm = mean of ${meta.warmPasses}")
        add("DFN_BENCH xRT = audio seconds per wall second (higher is faster)")
        add("DFN_BENCH baseline = current feed, forward = N-hop process() calls (informational)")
        add(
            String.format(
                Locale.ROOT,
                ROW_FORMAT,
                "label",
                "mode",
                "chunk",
                "cold ms",
                "cold xRT",
                "warm ms",
                "warm xRT",
                "warm cpu",
                "status",
            ),
        )
        rows.forEach { add(formatRow(it)) }
    }

    fun log() = table().forEach { line ->
        Log.i(BENCHMARK_TAG, line)
        println(line)
    }

    fun writeTo(file: File) {
        file.parentFile?.mkdirs()
        file.writeText(toJson())
        Log.i(BENCHMARK_TAG, "report written to ${file.absolutePath}")
    }

    fun toJson(): String = benchmarkJson.encodeToString(toPayload())

    private fun toPayload(): BenchmarkPayload = BenchmarkPayload(
        bench = "dfn_bench",
        source = "instrumentation",
        generatedAt = Instant.now().toString(),
        device = BenchmarkDevice(
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            apiLevel = Build.VERSION.SDK_INT,
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
        ),
        model = BenchmarkModel(
            files = meta.modelFileSizes,
            totalBytes = meta.modelBytes,
        ),
        input = BenchmarkInput(
            wav = meta.clipName,
            format = "pcm16 mono",
            sampleRate = meta.sampleRate,
            samples = meta.clipSamples,
            durationSeconds = audioSeconds,
        ),
        run = BenchmarkRun(
            passes = meta.warmPasses + 1,
            warmPasses = meta.warmPasses,
            latencySamples = meta.latencySamples,
            frames = meta.chunkFrames,
            speedUnit = "audio seconds per wall second",
            framesNote = "frames above 1 are informational: the engine still decodes one hop per " +
                "model call, so those rows only batch several hops into one process() call",
        ),
        runs = rows.map(::toRowPayload),
    )

    private fun formatRow(row: BenchmarkRow): String {
        val hasWarm = row.warm.isNotEmpty()
        return String.format(
            Locale.ROOT,
            ROW_FORMAT,
            row.label,
            if (row.forwardLooking) "forward" else "baseline",
            row.chunkSamples.toString(),
            row.cold?.let { formatMillis(it.wallNanos.toDouble()) } ?: NO_VALUE,
            row.cold?.let { formatFactor(realtimeFactor(it.wallNanos.toDouble())) } ?: NO_VALUE,
            if (hasWarm) formatMillis(row.meanWarmWallNanos) else NO_VALUE,
            if (hasWarm) formatFactor(realtimeFactor(row.meanWarmWallNanos)) else NO_VALUE,
            row.meanWarmCpuNanos?.let { formatMillis(it.toDouble()) } ?: NO_VALUE,
            row.status,
        )
    }

    private fun toRowPayload(row: BenchmarkRow): BenchmarkRowPayload = BenchmarkRowPayload(
        chunk = row.label,
        chunkSamples = row.chunkSamples,
        chunkFrames = row.chunkFrames,
        mode = if (row.forwardLooking) "forward-looking" else "baseline",
        forwardLooking = row.forwardLooking,
        calls = callCount(row),
        outputSamples = row.outputSamples,
        status = row.status,
        cold = row.cold?.let { toTimingPayload(it.wallNanos.toDouble(), it.cpuNanos, null) },
        warm = if (row.warm.isEmpty()) {
            null
        } else {
            toTimingPayload(row.meanWarmWallNanos, row.meanWarmCpuNanos, row.warm.size)
        },
        passes = buildList {
            row.cold?.let { add(toPassPayload(it, 1)) }
            row.warm.forEachIndexed { index, pass -> add(toPassPayload(pass, index + 2)) }
        },
    )

    private fun toTimingPayload(
        wallNanos: Double,
        cpuNanos: Long?,
        passes: Int?,
    ): BenchmarkTiming = BenchmarkTiming(
        wallMs = wallNanos / NANOS_PER_MILLI,
        cpuMs = cpuMillis(cpuNanos),
        speed = realtimeFactor(wallNanos),
        wallCpuRatio = wallCpuRatio(wallNanos, cpuNanos),
        passes = passes,
    )

    private fun toPassPayload(pass: BenchmarkPass, index: Int): BenchmarkPassPayload =
        BenchmarkPassPayload(
            pass = index,
            wallMs = pass.wallNanos / NANOS_PER_MILLI,
            cpuMs = cpuMillis(pass.cpuNanos),
            speed = realtimeFactor(pass.wallNanos.toDouble()),
            wallCpuRatio = wallCpuRatio(pass.wallNanos.toDouble(), pass.cpuNanos),
        )

    private fun callCount(row: BenchmarkRow): Int =
        if (row.chunkSamples <= 0) 0 else (meta.clipSamples + row.chunkSamples - 1) / row.chunkSamples

    private fun cpuMillis(nanos: Long?): Double? =
        nanos?.takeIf { it >= 0L }?.let { it / NANOS_PER_MILLI }

    private fun wallCpuRatio(wallNanos: Double, cpuNanos: Long?): Double? {
        val cpu = cpuNanos?.takeIf { it > 0L } ?: return null
        return wallNanos / cpu.toDouble()
    }

    private fun formatMillis(nanos: Double): String =
        String.format(Locale.ROOT, "%.1fms", nanos / NANOS_PER_MILLI)

    private fun formatFactor(factor: Double): String =
        String.format(Locale.ROOT, "%.2fx", factor)
}

@Serializable
private data class BenchmarkPayload(
    @SerialName("bench") val bench: String,
    @SerialName("source") val source: String,
    @SerialName("generated_at") val generatedAt: String,
    @SerialName("device") val device: BenchmarkDevice,
    @SerialName("model") val model: BenchmarkModel,
    @SerialName("input") val input: BenchmarkInput,
    @SerialName("run") val run: BenchmarkRun,
    @SerialName("runs") val runs: List<BenchmarkRowPayload>,
)

@Serializable
private data class BenchmarkDevice(
    @SerialName("manufacturer") val manufacturer: String,
    @SerialName("model") val model: String,
    @SerialName("api_level") val apiLevel: Int,
    @SerialName("abi") val abi: String,
)

@Serializable
private data class BenchmarkModel(
    @SerialName("files") val files: Map<String, Long>,
    @SerialName("total_bytes") val totalBytes: Long,
)

@Serializable
private data class BenchmarkInput(
    @SerialName("wav") val wav: String,
    @SerialName("format") val format: String,
    @SerialName("sample_rate") val sampleRate: Int,
    @SerialName("samples") val samples: Int,
    @SerialName("duration_s") val durationSeconds: Double,
)

@Serializable
private data class BenchmarkRun(
    @SerialName("passes") val passes: Int,
    @SerialName("warm_passes") val warmPasses: Int,
    @SerialName("latency_samples") val latencySamples: Int,
    @SerialName("frames") val frames: List<Int>,
    @SerialName("speed_unit") val speedUnit: String,
    @SerialName("frames_note") val framesNote: String,
)

@Serializable
private data class BenchmarkRowPayload(
    @SerialName("chunk") val chunk: String,
    @SerialName("chunk_samples") val chunkSamples: Int,
    @SerialName("chunk_frames") val chunkFrames: Int,
    @SerialName("mode") val mode: String,
    @SerialName("forward_looking") val forwardLooking: Boolean,
    @SerialName("calls") val calls: Int,
    @SerialName("output_samples") val outputSamples: Int,
    @SerialName("status") val status: String,
    @SerialName("cold") val cold: BenchmarkTiming? = null,
    @SerialName("warm") val warm: BenchmarkTiming? = null,
    @SerialName("passes") val passes: List<BenchmarkPassPayload>,
)

@Serializable
private data class BenchmarkTiming(
    @SerialName("wall_ms") val wallMs: Double,
    @SerialName("cpu_ms") val cpuMs: Double?,
    @SerialName("speed") val speed: Double,
    @SerialName("wall_cpu_ratio") val wallCpuRatio: Double?,
    @SerialName("passes") val passes: Int? = null,
)

@Serializable
private data class BenchmarkPassPayload(
    @SerialName("pass") val pass: Int,
    @SerialName("wall_ms") val wallMs: Double,
    @SerialName("cpu_ms") val cpuMs: Double?,
    @SerialName("speed") val speed: Double,
    @SerialName("wall_cpu_ratio") val wallCpuRatio: Double?,
)

private fun meanNanos(values: List<Long>): Double =
    if (values.isEmpty()) 0.0 else values.sumOf { it.toDouble() } / values.size
