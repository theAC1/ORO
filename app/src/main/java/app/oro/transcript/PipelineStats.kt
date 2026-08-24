package app.oro.transcript

/**
 * Aggregated performance metrics for the transcription pipeline.
 * Collected always (cheap), displayed in debug builds only.
 */
data class PipelineStats(
    val modelLoadMs: Long? = null,
    val segmentCount: Int = 0,
    val totalAudioMs: Long = 0,
    val totalDecodeMs: Long = 0,
    val lastFinalizeMs: Long? = null,
) {
    /** Real-time factor: decode time / audio time. Below 1.0 = faster than real time. */
    val averageRtf: Double?
        get() = if (totalAudioMs > 0) totalDecodeMs.toDouble() / totalAudioMs else null

    fun addSegment(audioMs: Long, decodeMs: Long): PipelineStats = copy(
        segmentCount = segmentCount + 1,
        totalAudioMs = totalAudioMs + audioMs,
        totalDecodeMs = totalDecodeMs + decodeMs,
    )
}
