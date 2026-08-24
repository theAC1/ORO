package app.oro.transcript

/** One transcribed VAD segment: how much audio, how long the decode took. */
data class SegmentMetric(val audioMs: Long, val decodeMs: Long) {
    val rtf: Double
        get() = if (audioMs > 0) decodeMs.toDouble() / audioMs else 0.0
}

/**
 * Aggregated performance metrics for the transcription pipeline.
 * Collected always (cheap), displayed in debug builds only.
 */
data class PipelineStats(
    val modelLoadMs: Long? = null,
    val segments: List<SegmentMetric> = emptyList(),
    val lastFinalizeMs: Long? = null,
) {
    val segmentCount: Int get() = segments.size
    val totalAudioMs: Long get() = segments.sumOf { it.audioMs }
    val totalDecodeMs: Long get() = segments.sumOf { it.decodeMs }

    /** Real-time factor: decode time / audio time. Below 1.0 = faster than real time. */
    val averageRtf: Double?
        get() = totalAudioMs.takeIf { it > 0 }?.let { totalDecodeMs.toDouble() / it }

    /** First segment is the warmup indicator (graph/JIT cold start). */
    val firstRtf: Double? get() = segments.firstOrNull()?.rtf
    val minRtf: Double? get() = segments.minOfOrNull { it.rtf }
    val maxRtf: Double? get() = segments.maxOfOrNull { it.rtf }

    /** Average VAD segment length — direct input for pause-detection tuning (#1). */
    val averageSegmentSec: Double?
        get() = segments.takeIf { it.isNotEmpty() }?.let { totalAudioMs / 1000.0 / it.size }

    fun addSegment(audioMs: Long, decodeMs: Long): PipelineStats = copy(
        segments = (segments + SegmentMetric(audioMs, decodeMs)).takeLast(MAX_SEGMENTS),
    )

    private companion object {
        const val MAX_SEGMENTS = 100
    }
}
