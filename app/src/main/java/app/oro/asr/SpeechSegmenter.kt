package app.oro.asr

/** Seam for voice-activity segmentation, so the pipeline is testable without native code. */
interface SpeechSegmenter {
    /** Accepts one fixed-size chunk; returns any speech segments that closed. */
    fun feed(chunk: FloatArray): List<FloatArray>

    /** Flushes trailing audio at end of recording; returns the remaining segments. */
    fun flush(): List<FloatArray>

    fun reset()

    fun release()
}
